package com.dylanhsu.warehouse.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.dylanhsu.warehouse.entity.EmployeeEntity;
import com.dylanhsu.warehouse.entity.EmployeeRole;
import com.dylanhsu.warehouse.entity.LocationEntity;
import com.dylanhsu.warehouse.entity.OperationLogEntity;
import com.dylanhsu.warehouse.entity.OperationType;
import com.dylanhsu.warehouse.entity.ProductEntity;
import com.dylanhsu.warehouse.model.LocationStatus;
import com.dylanhsu.warehouse.model.TemperatureZone;
import com.dylanhsu.warehouse.repository.EmployeeRepository;
import com.dylanhsu.warehouse.repository.LocationRepository;
import com.dylanhsu.warehouse.repository.OperationLogRepository;
import com.dylanhsu.warehouse.repository.ProductRepository;
import com.dylanhsu.warehouse.repository.ZoneRepository;
import com.dylanhsu.warehouse.service.ZoneService;
import com.dylanhsu.warehouse.web.dto.ZoneDtos.ZoneRequest;

/**
 * 首次啟動的種子資料。
 *
 * H2 是檔案式資料庫（./data/warehouse.mv.db），只有資料庫是空的
 * 才會播種；之後重啟都用你自己維護過的資料，改過的庫區/人員不會被蓋掉。
 *
 * 播種內容：5 個庫區、8 位人員、10 項貨品、
 * 隨機鋪 ~65% 庫存、再補一天份的歷史作業紀錄（讓趨勢圖開場就有曲線）。
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final ZoneRepository zoneRepository;
    private final ZoneService zoneService;
    private final EmployeeRepository employeeRepository;
    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;
    private final OperationLogRepository logRepository;

    public DataSeeder(
            ZoneRepository zoneRepository,
            ZoneService zoneService,
            EmployeeRepository employeeRepository,
            ProductRepository productRepository,
            LocationRepository locationRepository,
            OperationLogRepository logRepository) {
        this.zoneRepository = zoneRepository;
        this.zoneService = zoneService;
        this.employeeRepository = employeeRepository;
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
        this.logRepository = logRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (zoneRepository.count() > 0) {
            return;
        }
        seedZones();
        seedEmployees();
        List<ProductEntity> products = seedProducts();
        seedInventory(products);
        seedHistoryLogs(products);
    }

    private void seedZones() {
        List<ZoneRequest> zones = List.of(
                new ZoneRequest("A", "A 區・常溫儲區", TemperatureZone.AMBIENT, 3, 10, 4, -19, -12, null),
                new ZoneRequest("B", "B 區・常溫儲區", TemperatureZone.AMBIENT, 3, 10, 4, -19, 2, null),
                new ZoneRequest("C", "C 區・冷藏儲區", TemperatureZone.CHILLED, 2, 8, 3, -2, -12, null),
                new ZoneRequest("D", "D 區・冷凍儲區", TemperatureZone.FROZEN, 2, 8, 3, -2, -3, null),
                // E 區是出貨暫存，貨物直接堆地面等裝車，所以只有 1 層
                new ZoneRequest("E", "E 區・出貨暫存", TemperatureZone.AMBIENT, 2, 12, 1, -2, 7, null));
        zones.forEach(zoneService::create);
    }

    private void seedEmployees() {
        List<EmployeeEntity> employees = List.of(
                new EmployeeEntity("EMP-001", "張志明", EmployeeRole.PICKER, true),
                new EmployeeEntity("EMP-002", "李美玲", EmployeeRole.PICKER, true),
                new EmployeeEntity("EMP-003", "王建國", EmployeeRole.FORKLIFT, true),
                new EmployeeEntity("EMP-004", "陳雅婷", EmployeeRole.PICKER, true),
                new EmployeeEntity("EMP-005", "林俊傑", EmployeeRole.FORKLIFT, true),
                new EmployeeEntity("EMP-006", "黃淑芬", EmployeeRole.INSPECTOR, true),
                new EmployeeEntity("EMP-007", "吳承翰", EmployeeRole.PICKER, true),
                new EmployeeEntity("EMP-008", "蔡宗霖", EmployeeRole.MANAGER, true));
        employeeRepository.saveAll(employees);
    }

    private List<ProductEntity> seedProducts() {
        List<ProductEntity> products = List.of(
                new ProductEntity("SKU-1001", "礦泉水 600ml（24 入）", TemperatureZone.AMBIENT, 120),
                new ProductEntity("SKU-1002", "抽取式衛生紙（10 包）", TemperatureZone.AMBIENT, 100),
                new ProductEntity("SKU-1003", "洗衣精 4L", TemperatureZone.AMBIENT, 80),
                new ProductEntity("SKU-1004", "咖啡豆 1kg", TemperatureZone.AMBIENT, 90),
                new ProductEntity("SKU-1005", "白米 10kg", TemperatureZone.AMBIENT, 60),
                new ProductEntity("SKU-2001", "鮮乳 936ml", TemperatureZone.CHILLED, 100),
                new ProductEntity("SKU-2002", "希臘式優格", TemperatureZone.CHILLED, 110),
                new ProductEntity("SKU-2003", "溫室生菜沙拉", TemperatureZone.CHILLED, 80),
                new ProductEntity("SKU-3001", "冷凍熟水餃（50 顆）", TemperatureZone.FROZEN, 100),
                new ProductEntity("SKU-3002", "香草冰淇淋 473ml", TemperatureZone.FROZEN, 90));
        return productRepository.saveAll(products);
    }

    /** 隨機把 ~65% 的庫位鋪上溫層相符的貨，少數幾格設成鎖定（盤點中） */
    private void seedInventory(List<ProductEntity> products) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        List<LocationEntity> locations = locationRepository.findAllWithZoneAndProduct();
        for (LocationEntity location : locations) {
            if (random.nextDouble() > 0.65) {
                continue;
            }
            List<ProductEntity> candidates = products.stream()
                    .filter(product -> product.getTemperature() == location.getZone().getTemperature())
                    .toList();
            if (candidates.isEmpty()) {
                continue;
            }
            ProductEntity product = candidates.get(random.nextInt(candidates.size()));
            int capacity = product.getCapacityPerLocation();
            location.setProduct(product);
            location.setQuantity(random.nextInt(capacity / 4, capacity + 1));
            location.refreshStatus();
            // 5% 的有貨庫位正在盤點 → 鎖定
            if (random.nextDouble() < 0.05) {
                location.setStatus(LocationStatus.LOCKED);
            }
        }
        locationRepository.saveAll(locations);
    }

    /**
     * 回填今天的歷史作業紀錄。
     *
     * 趨勢圖是從作業紀錄彙總出來的；沒有這一段，開站時整條線都是 0。
     * 曲線形狀模擬常見的日間節奏：早上進貨多、下午出貨多。
     */
    private void seedHistoryLogs(List<ProductEntity> products) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        List<String> operators = employeeRepository.findAll().stream()
                .map(EmployeeEntity::getName)
                .toList();
        int currentHour = LocalTime.now().getHour();

        for (int hour = 7; hour <= currentHour; hour++) {
            int inboundCount = hour <= 12 ? random.nextInt(4, 8) : random.nextInt(1, 4);
            int outboundCount = hour >= 13 ? random.nextInt(4, 9) : random.nextInt(1, 4);
            for (int i = 0; i < inboundCount; i++) {
                logRepository.save(historyLog(OperationType.INBOUND, products, operators, hour, random));
            }
            for (int i = 0; i < outboundCount; i++) {
                logRepository.save(historyLog(OperationType.OUTBOUND, products, operators, hour, random));
            }
        }
    }

    private OperationLogEntity historyLog(
            OperationType type, List<ProductEntity> products, List<String> operators,
            int hour, ThreadLocalRandom random) {
        ProductEntity product = products.get(random.nextInt(products.size()));
        LocalDateTime time = LocalDateTime.of(
                LocalDate.now(), LocalTime.of(hour, random.nextInt(0, 60), random.nextInt(0, 60)));
        return new OperationLogEntity(
                time, type, product.getSku(), product.getName(),
                random.nextInt(30, 71), "（歷史回填）",
                operators.get(random.nextInt(operators.size())));
    }
}
