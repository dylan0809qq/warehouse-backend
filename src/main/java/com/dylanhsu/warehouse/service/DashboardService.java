package com.dylanhsu.warehouse.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;

import com.dylanhsu.warehouse.entity.EmployeeEntity;
import com.dylanhsu.warehouse.entity.LocationEntity;
import com.dylanhsu.warehouse.entity.OperationLogEntity;
import com.dylanhsu.warehouse.entity.OperationType;
import com.dylanhsu.warehouse.entity.ZoneEntity;
import com.dylanhsu.warehouse.model.AlertLevel;
import com.dylanhsu.warehouse.model.DashboardSnapshot;
import com.dylanhsu.warehouse.model.FulfillmentMetric;
import com.dylanhsu.warehouse.model.InOutTrendPoint;
import com.dylanhsu.warehouse.model.LocationStatus;
import com.dylanhsu.warehouse.model.PickingPerformance;
import com.dylanhsu.warehouse.model.StockAgeBucket;
import com.dylanhsu.warehouse.model.StorageLocation;
import com.dylanhsu.warehouse.model.TaskStatus;
import com.dylanhsu.warehouse.model.TaskType;
import com.dylanhsu.warehouse.model.WarehouseAlert;
import com.dylanhsu.warehouse.model.WarehouseLayout;
import com.dylanhsu.warehouse.model.WarehouseOverview;
import com.dylanhsu.warehouse.model.WarehouseTask;
import com.dylanhsu.warehouse.model.ZoneLayout;
import com.dylanhsu.warehouse.model.ZoneUsage;
import com.dylanhsu.warehouse.repository.EmployeeRepository;
import com.dylanhsu.warehouse.repository.LocationRepository;
import com.dylanhsu.warehouse.repository.OperationLogRepository;
import com.dylanhsu.warehouse.repository.ZoneRepository;

/**
 * 大屏快照的組裝者。
 *
 * 資料分成兩類，來源涇渭分明：
 *
 * 【資料庫的事實】—— 庫區配置、每格庫位放什麼、進出貨統計、24 小時趨勢。
 * 這些全部從 DB 現算，你在管理頁做的每一筆 CRUD / 出入庫，
 * 下一次 rebuild 就會反映在大屏上。
 *
 * 【記憶體的氛圍】—— 倉溫濕度、工單進度、告警、揀貨排行、履約指標。
 * 這些是示意性質的模擬數據（真實系統會來自感測器與工單系統），
 * 放在記憶體裡每 5 秒推進一步，讓大屏看起來是活的。
 */
@Service
public class DashboardService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("MM/dd HH:mm:ss");
    private static final DateTimeFormatter HOUR_MINUTE_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private static final String WAREHOUSE_NAME = "桃園物流中心・一號倉";

    private static final List<String> DEVICES = List.of(
            "FL-01", "FL-02", "FL-03", "FL-04",
            "AGV-01", "AGV-02", "AGV-03", "PDA-07", "PDA-11");

    private record AlertTemplate(String type, AlertLevel level, String message) {
    }

    private static final List<AlertTemplate> ALERT_TEMPLATES = List.of(
            new AlertTemplate("溫控異常", AlertLevel.HIGH, "冷凍區溫度 -15.2°C，高於設定上限 -18°C"),
            new AlertTemplate("庫位滿載", AlertLevel.MEDIUM, "儲區可用庫位低於 10%，建議安排移倉"),
            new AlertTemplate("出貨逾時", AlertLevel.HIGH, "訂單超過承諾出貨時間 45 分鐘未完成揀貨"),
            new AlertTemplate("效期預警", AlertLevel.MEDIUM, "批號 LOT-24118 距到期日 21 天，建議優先出貨"),
            new AlertTemplate("盤點差異", AlertLevel.LOW, "循環盤點帳差 3 件，待覆盤確認"),
            new AlertTemplate("設備離線", AlertLevel.MEDIUM, "AGV-03 電量 12%，已自動返回充電樁"),
            new AlertTemplate("揀錯回報", AlertLevel.LOW, "出貨複核發現揀錯 1 件，已即時更正"),
            new AlertTemplate("月台壅塞", AlertLevel.MEDIUM, "出貨月台待裝車棧板數 18 板，超過容量"));

    private final ZoneRepository zoneRepository;
    private final LocationRepository locationRepository;
    private final EmployeeRepository employeeRepository;
    private final OperationLogRepository logRepository;
    private final SnapshotBroadcaster broadcaster;

    /** 當前快照，HTTP 執行緒讀、排程執行緒寫，AtomicReference 保證整份換 */
    private final AtomicReference<DashboardSnapshot> current = new AtomicReference<>();

    // ---- 以下是記憶體裡的「氛圍」狀態 ----
    private double ambientTemperature = 22.5;
    private double humidity = 52;
    private int delayedOrders = 3;
    private final List<WarehouseTask> tasks = new ArrayList<>();
    private final List<WarehouseAlert> alerts = new ArrayList<>();
    /** 每位揀貨員的當前效率（件/小時），每 tick 小幅漂移 */
    private final Map<String, Integer> pickingSpeed = new HashMap<>();
    private double onTimeRate = 96.5;
    private int todayShipped;
    private List<StockAgeBucket> stockAges;

    public DashboardService(
            ZoneRepository zoneRepository,
            LocationRepository locationRepository,
            EmployeeRepository employeeRepository,
            OperationLogRepository logRepository,
            SnapshotBroadcaster broadcaster) {
        this.zoneRepository = zoneRepository;
        this.locationRepository = locationRepository;
        this.employeeRepository = employeeRepository;
        this.logRepository = logRepository;
        this.broadcaster = broadcaster;
        this.todayShipped = randomInt(820, 980);
    }

    /** REST / SSE 初次連線用。第一次被呼叫時才組快照（那時種子資料已就緒） */
    public synchronized DashboardSnapshot snapshot() {
        DashboardSnapshot snapshot = current.get();
        if (snapshot == null) {
            snapshot = build();
            current.set(snapshot);
        }
        return snapshot;
    }

    /** CRUD / 出入庫 / 模擬器改完資料後呼叫：重組快照並推給所有大屏 */
    public synchronized void rebuildAndBroadcast() {
        DashboardSnapshot snapshot = build();
        current.set(snapshot);
        broadcaster.publish(snapshot);
    }

    /** 推進記憶體裡的模擬狀態（LiveSimulator 每 5 秒呼叫一次） */
    public synchronized void advanceSimulatedState() {
        ambientTemperature = round(clamp(ambientTemperature + randomDouble(-0.3, 0.3), 18, 26), 1);
        humidity = round(clamp(humidity + randomDouble(-0.8, 0.8), 40, 70), 1);
        delayedOrders = clamp(delayedOrders + randomInt(-1, 1), 0, 12);
        onTimeRate = clamp(round(onTimeRate + randomDouble(-0.4, 0.4), 1), 90, 100);
        todayShipped += randomInt(0, 4);

        // 工單推進；完成的換一張新工單進來
        List<String> operators = activeOperatorNames();
        List<String> zoneCodes = zoneCodes();
        tasks.replaceAll(task -> advanceTask(task, operators, zoneCodes));

        // 30% 機率插入一筆新告警，只留最近 18 筆
        if (ThreadLocalRandom.current().nextDouble() < 0.3 && !zoneCodes.isEmpty()) {
            alerts.add(0, buildAlert(LocalDateTime.now(), zoneCodes));
            if (alerts.size() > 18) {
                alerts.subList(18, alerts.size()).clear();
            }
        }

        // 揀貨效率漂移
        pickingSpeed.replaceAll((name, speed) -> clamp(speed + randomInt(-8, 10), 60, 320));
    }

    // ==================== 快照組裝 ====================

    private DashboardSnapshot build() {
        List<ZoneEntity> zones = zoneRepository.findAllByOrderByCodeAsc();
        List<LocationEntity> locations = locationRepository.findAllWithZoneAndProduct();
        List<EmployeeEntity> activeEmployees = employeeRepository.findByActiveTrueOrderByEmployeeNoAsc();
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        List<OperationLogEntity> todayLogs = logRepository.findByCreatedAtAfter(todayStart);

        ensureSimulatedStateReady(zones, activeEmployees);

        Map<Long, List<LocationEntity>> locationsByZone = locations.stream()
                .collect(Collectors.groupingBy(location -> location.getZone().getId()));

        WarehouseLayout layout = new WarehouseLayout(
                WAREHOUSE_NAME, ambientTemperature, humidity,
                zones.stream()
                        .map(zone -> toZoneLayout(zone, locationsByZone.getOrDefault(zone.getId(), List.of())))
                        .toList());

        List<ZoneUsage> zoneUsages = layout.zones().stream().map(this::toZoneUsage).toList();

        int totalLocations = locations.size();
        int usedLocations = (int) locations.stream()
                .filter(location -> location.getStatus() != LocationStatus.EMPTY)
                .count();

        WarehouseOverview overview = new WarehouseOverview(
                totalLocations,
                usedLocations,
                totalLocations == 0 ? 0
                        : round((totalLocations - usedLocations) / (double) totalLocations * 100, 1),
                (int) todayLogs.stream().filter(log -> log.getType() == OperationType.INBOUND).count(),
                (int) todayLogs.stream().filter(log -> log.getType() == OperationType.OUTBOUND).count(),
                (int) tasks.stream().filter(task -> task.status() != TaskStatus.DONE).count(),
                activeEmployees.size(),
                delayedOrders);

        return new DashboardSnapshot(
                LocalTime.now().format(TIME_FORMAT),
                overview,
                zoneUsages,
                List.copyOf(alerts),
                layout,
                List.copyOf(tasks),
                buildTrend(todayLogs),
                buildPickingRank(activeEmployees),
                new FulfillmentMetric(
                        onTimeRate,
                        4.4,
                        99.2,
                        todayShipped,
                        1200),
                stockAges);
    }

    private ZoneLayout toZoneLayout(ZoneEntity zone, List<LocationEntity> locations) {
        return new ZoneLayout(
                zone.getCode(), zone.getName(), zone.getTemperature(),
                zone.getRows(), zone.getCols(), zone.getLevels(),
                zone.getOriginX(), zone.getOriginZ(),
                locations.stream()
                        .sorted(Comparator.comparing(LocationEntity::getCode))
                        .map(location -> new StorageLocation(
                                location.getCode(),
                                location.getRowNo(),
                                location.getColNo(),
                                location.getLevelNo(),
                                location.getStatus(),
                                location.fillRate(),
                                location.getProduct() == null ? null : location.getProduct().getSku()))
                        .toList());
    }

    private ZoneUsage toZoneUsage(ZoneLayout zone) {
        int total = zone.locations().size();
        int used = (int) zone.locations().stream()
                .filter(location -> location.status() != LocationStatus.EMPTY)
                .count();
        return new ZoneUsage(
                zone.zoneCode(), zone.zoneName(), zone.temperature(),
                used, total, total == 0 ? 0 : round(used / (double) total * 100, 1));
    }

    /** 24 小時趨勢：把今天的作業紀錄按小時彙總，這是真的統計不是亂數 */
    private List<InOutTrendPoint> buildTrend(List<OperationLogEntity> todayLogs) {
        int[] inbound = new int[24];
        int[] outbound = new int[24];
        int[] orders = new int[24];
        todayLogs.forEach(log -> {
            int hour = log.getCreatedAt().getHour();
            if (log.getType() == OperationType.INBOUND) {
                inbound[hour] += log.getQuantity();
            } else {
                outbound[hour] += log.getQuantity();
                orders[hour]++;
            }
        });
        return IntStream.range(0, 24)
                .mapToObj(hour -> new InOutTrendPoint(
                        "%02d:00".formatted(hour), inbound[hour], outbound[hour], orders[hour]))
                .toList();
    }

    /** 揀貨排行：人來自 DB（在職者優先取前 6 位），效率是記憶體裡漂移的模擬值 */
    private List<PickingPerformance> buildPickingRank(List<EmployeeEntity> activeEmployees) {
        return activeEmployees.stream()
                .limit(6)
                .map(employee -> {
                    int speed = pickingSpeed.computeIfAbsent(employee.getName(), name -> randomInt(120, 300));
                    // 準確率用名字雜湊出一個穩定值，不會每 5 秒跳來跳去
                    double accuracy = round(97.5 + Math.abs(employee.getName().hashCode()) % 240 / 100.0, 1);
                    return new PickingPerformance(employee.getName(), pickDevice(employee.getName()), speed, accuracy);
                })
                .sorted(Comparator.comparingInt(PickingPerformance::linesPerHour).reversed())
                .toList();
    }

    /** 同一個人固定配同一台設備（用名字雜湊選），看起來才像排班而不是抽獎 */
    private String pickDevice(String operatorName) {
        return DEVICES.get(Math.abs(operatorName.hashCode()) % DEVICES.size());
    }

    // ==================== 記憶體模擬狀態的初始化 ====================

    /** 工單、告警、庫齡這些記憶體狀態第一次用到時才建（要等種子資料進了 DB 才有人名/庫區可用） */
    private void ensureSimulatedStateReady(List<ZoneEntity> zones, List<EmployeeEntity> activeEmployees) {
        List<String> zoneCodes = zones.stream().map(ZoneEntity::getCode).toList();
        List<String> operators = activeEmployees.stream().map(EmployeeEntity::getName).toList();

        if (tasks.isEmpty() && !zoneCodes.isEmpty()) {
            IntStream.range(0, 12).forEach(i -> tasks.add(buildTask(operators, zoneCodes)));
        }
        if (alerts.isEmpty() && !zoneCodes.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            IntStream.range(0, 14).forEach(index -> alerts.add(
                    buildAlert(now.minusSeconds((long) index * randomInt(180, 1080)), zoneCodes)));
        }
        if (stockAges == null) {
            stockAges = buildStockAges();
        }
    }

    private WarehouseTask advanceTask(WarehouseTask task, List<String> operators, List<String> zoneCodes) {
        if (task.status() == TaskStatus.DONE) {
            return buildTask(operators, zoneCodes);
        }
        int progress = clamp(task.progress() + randomInt(2, 12), 0, 100);
        int elapsedMinutes = task.elapsedMinutes() + 1;
        TaskStatus status = TaskStatus.RUNNING;
        if (progress >= 100) {
            status = TaskStatus.DONE;
        } else if (elapsedMinutes > 45) {
            status = TaskStatus.DELAYED;
        }
        return new WarehouseTask(
                task.taskNo(), task.type(), task.zoneCode(), task.operator(), task.device(),
                task.startTime(), progress, elapsedMinutes, status);
    }

    private WarehouseTask buildTask(List<String> operators, List<String> zoneCodes) {
        int elapsedMinutes = randomInt(1, 38);
        int progress = randomInt(5, 95);
        LocalTime startedAt = LocalTime.now().minusMinutes(elapsedMinutes);
        return new WarehouseTask(
                "WT" + randomInt(100000, 999999),
                pick(List.of(TaskType.values())),
                zoneCodes.isEmpty() ? "-" : pick(zoneCodes),
                operators.isEmpty() ? "（未指派）" : pick(operators),
                pick(DEVICES),
                startedAt.format(HOUR_MINUTE_FORMAT),
                progress,
                elapsedMinutes,
                elapsedMinutes > 30 && progress < 60 ? TaskStatus.DELAYED : TaskStatus.RUNNING);
    }

    private WarehouseAlert buildAlert(LocalDateTime time, List<String> zoneCodes) {
        AlertTemplate template = pick(ALERT_TEMPLATES);
        return new WarehouseAlert(
                "ALT-" + randomInt(100000, 999999),
                time.format(DATE_TIME_FORMAT),
                template.level(),
                pick(zoneCodes),
                template.type(),
                template.message());
    }

    private List<StockAgeBucket> buildStockAges() {
        record Bucket(String label, boolean slowMoving) {
        }
        List<Bucket> buckets = List.of(
                new Bucket("0-30天", false),
                new Bucket("31-60天", false),
                new Bucket("61-90天", false),
                new Bucket("91-180天", true),
                new Bucket("180天以上", true));
        return IntStream.range(0, buckets.size())
                .mapToObj(index -> {
                    double scale = 1.0 / (index + 1);
                    Bucket bucket = buckets.get(index);
                    return new StockAgeBucket(
                            bucket.label(),
                            (int) Math.round(randomInt(280, 460) * scale),
                            (int) Math.round(randomInt(9000, 16000) * scale),
                            round(randomInt(600, 1400) * scale, 1),
                            bucket.slowMoving());
                })
                .toList();
    }

    private List<String> activeOperatorNames() {
        return employeeRepository.findByActiveTrueOrderByEmployeeNoAsc().stream()
                .map(EmployeeEntity::getName)
                .toList();
    }

    private List<String> zoneCodes() {
        return zoneRepository.findAllByOrderByCodeAsc().stream().map(ZoneEntity::getCode).toList();
    }

    // ==================== 小工具 ====================

    private int randomInt(int min, int max) {
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }

    private double randomDouble(double min, double max) {
        return ThreadLocalRandom.current().nextDouble(min, max);
    }

    private <T> T pick(List<T> list) {
        return list.get(ThreadLocalRandom.current().nextInt(list.size()));
    }

    private int clamp(int value, int min, int max) {
        return Math.min(Math.max(value, min), max);
    }

    private double clamp(double value, double min, double max) {
        return Math.min(Math.max(value, min), max);
    }

    private double round(double value, int digits) {
        double factor = Math.pow(10, digits);
        return Math.round(value * factor) / factor;
    }
}
