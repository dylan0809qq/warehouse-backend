package com.dylanhsu.warehouse.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dylanhsu.warehouse.entity.LocationEntity;
import com.dylanhsu.warehouse.entity.OperationLogEntity;
import com.dylanhsu.warehouse.entity.OperationType;
import com.dylanhsu.warehouse.entity.ProductEntity;
import com.dylanhsu.warehouse.model.LocationStatus;
import com.dylanhsu.warehouse.repository.LocationRepository;
import com.dylanhsu.warehouse.repository.OperationLogRepository;
import com.dylanhsu.warehouse.repository.ProductRepository;
import com.dylanhsu.warehouse.web.dto.OperationDtos.OperationResult;
import com.dylanhsu.warehouse.web.dto.OperationDtos.Placement;

/**
 * 倉儲作業核心：入庫上架、出庫揀貨。
 *
 * 這是整個系統唯一允許改動庫存的地方 ——
 * 不管是使用者從管理頁按的，還是模擬器裡的「虛擬作業員」，
 * 都走同一條路：改庫位 → 寫作業紀錄 → （呼叫端）重建大屏快照。
 * 所以大屏上的每一個數字都能對回一筆作業紀錄。
 *
 * 方法都是 @Transactional：分配到一半發現庫容/庫存不足會整筆回滾，
 * 不會留下「上了一半的架」。
 */
@Service
public class OperationService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("MM/dd HH:mm:ss");

    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;
    private final OperationLogRepository logRepository;

    public OperationService(
            ProductRepository productRepository,
            LocationRepository locationRepository,
            OperationLogRepository logRepository) {
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
        this.logRepository = logRepository;
    }

    /**
     * 入庫上架：把一批貨分配到庫位去。
     *
     * 選位策略（簡化版的真實 WMS 邏輯）：
     * 1. 先補「已放同品項且未滿」的庫位 —— 集中存放，揀貨路徑短
     * 2. 再開「溫層相符庫區的空庫位」—— 冷凍品只會進冷凍區
     * 3. 鎖定中（盤點）的庫位一律跳過
     * 一個庫位裝不下就自動分到下一個，全部裝不下則整筆回滾。
     */
    @Transactional
    public OperationResult inbound(String sku, int quantity, String operator) {
        ProductEntity product = requireProduct(sku);
        String operatorName = normalizeOperator(operator);

        List<LocationEntity> candidates = new ArrayList<>();
        // 1) 同品項未滿的庫位
        locationRepository.findBySkuOrderByCode(product.getSku()).stream()
                .filter(location -> location.getStatus() == LocationStatus.PARTIAL)
                .forEach(candidates::add);
        // 2) 溫層相符的空庫位
        locationRepository.findAllWithZoneAndProduct().stream()
                .filter(location -> location.getStatus() == LocationStatus.EMPTY)
                .filter(location -> location.getZone().getTemperature() == product.getTemperature())
                .sorted(Comparator.comparing(LocationEntity::getCode))
                .forEach(candidates::add);

        int remaining = quantity;
        List<Placement> placements = new ArrayList<>();
        for (LocationEntity location : candidates) {
            if (remaining <= 0) {
                break;
            }
            int free = location.getStatus() == LocationStatus.EMPTY
                    ? product.getCapacityPerLocation()
                    : location.freeCapacity();
            if (free <= 0) {
                continue;
            }
            int put = Math.min(remaining, free);
            location.setProduct(product);
            location.setQuantity(location.getQuantity() + put);
            location.refreshStatus();
            placements.add(new Placement(location.getCode(), put));
            remaining -= put;
        }

        if (remaining > 0) {
            // 丟例外讓交易回滾，前面已分配的部分不會生效
            throw new IllegalArgumentException(
                    "庫容不足：%s 溫層相符的可用庫位只能再收 %d 件（需求 %d 件）"
                            .formatted(product.getName(), quantity - remaining, quantity));
        }

        return logAndBuildResult(OperationType.INBOUND, product, quantity, placements, operatorName);
    }

    /**
     * 出庫揀貨：從存放該貨品的庫位把貨揀出來。
     *
     * 依庫位編號順序揀（近似先進先出），揀空的庫位釋放成空置，
     * 庫存不夠出則整筆回滾。
     */
    @Transactional
    public OperationResult outbound(String sku, int quantity, String operator) {
        ProductEntity product = requireProduct(sku);
        String operatorName = normalizeOperator(operator);

        List<LocationEntity> holdings = locationRepository.findBySkuOrderByCode(product.getSku()).stream()
                // 鎖定中的庫位在盤點，不能動它的貨
                .filter(location -> location.getStatus() != LocationStatus.LOCKED)
                .toList();

        int remaining = quantity;
        List<Placement> placements = new ArrayList<>();
        for (LocationEntity location : holdings) {
            if (remaining <= 0) {
                break;
            }
            int take = Math.min(remaining, location.getQuantity());
            location.setQuantity(location.getQuantity() - take);
            location.refreshStatus();
            placements.add(new Placement(location.getCode(), take));
            remaining -= take;
        }

        if (remaining > 0) {
            throw new IllegalArgumentException(
                    "庫存不足：%s 目前可出 %d 件（需求 %d 件）"
                            .formatted(product.getName(), quantity - remaining, quantity));
        }

        return logAndBuildResult(OperationType.OUTBOUND, product, quantity, placements, operatorName);
    }

    private OperationResult logAndBuildResult(
            OperationType type, ProductEntity product, int quantity,
            List<Placement> placements, String operator) {
        LocalDateTime now = LocalDateTime.now();
        String locationCodes = placements.stream()
                .map(placement -> "%s(%d)".formatted(placement.locationCode(), placement.quantity()))
                .collect(Collectors.joining(", "));
        logRepository.save(new OperationLogEntity(
                now, type, product.getSku(), product.getName(), quantity, locationCodes, operator));
        return new OperationResult(
                type, product.getSku(), product.getName(), quantity,
                placements, operator, now.format(TIME_FORMAT));
    }

    private ProductEntity requireProduct(String sku) {
        return productRepository.findBySku(sku.trim().toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("查無貨品：" + sku));
    }

    private String normalizeOperator(String operator) {
        return operator == null || operator.isBlank() ? "系統" : operator.trim();
    }
}
