package com.dylanhsu.warehouse.service;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.dylanhsu.warehouse.entity.EmployeeEntity;
import com.dylanhsu.warehouse.entity.ProductEntity;
import com.dylanhsu.warehouse.repository.EmployeeRepository;
import com.dylanhsu.warehouse.repository.ProductRepository;

/**
 * 虛擬作業員：讓倉庫自己動起來。
 *
 * 每 5 秒有六成機率隨機執行一筆入庫或出庫 ——
 * 走的是跟管理頁完全相同的 {@link OperationService}，
 * 所以模擬產生的每一筆變化同樣有作業紀錄、同樣即時反映在 3D 與趨勢圖。
 * 展示時就算沒有人操作，大屏也一直有真實邏輯在跑。
 */
@Component
public class LiveSimulator {

    private final OperationService operationService;
    private final ProductRepository productRepository;
    private final EmployeeRepository employeeRepository;
    private final DashboardService dashboardService;

    public LiveSimulator(
            OperationService operationService,
            ProductRepository productRepository,
            EmployeeRepository employeeRepository,
            DashboardService dashboardService) {
        this.operationService = operationService;
        this.productRepository = productRepository;
        this.employeeRepository = employeeRepository;
        this.dashboardService = dashboardService;
    }

    /** initialDelay 讓種子資料先寫完，第一拍不要跟 DataSeeder 搶 */
    @Scheduled(fixedRate = 5000, initialDelay = 5000)
    public void tick() {
        dashboardService.advanceSimulatedState();
        maybePerformRandomOperation();
        dashboardService.rebuildAndBroadcast();
    }

    private void maybePerformRandomOperation() {
        if (ThreadLocalRandom.current().nextDouble() > 0.6) {
            return;
        }
        List<ProductEntity> products = productRepository.findAll();
        if (products.isEmpty()) {
            return;
        }
        ProductEntity product = products.get(ThreadLocalRandom.current().nextInt(products.size()));
        String operator = randomOperator();

        try {
            if (ThreadLocalRandom.current().nextBoolean()) {
                operationService.inbound(
                        product.getSku(), ThreadLocalRandom.current().nextInt(20, 61), operator);
            } else {
                operationService.outbound(
                        product.getSku(), ThreadLocalRandom.current().nextInt(10, 41), operator);
            }
        } catch (IllegalArgumentException ignored) {
            // 庫容不足 / 庫存不夠出：這一拍跳過就好，跟現實一樣不是每張單都成立
        }
    }

    private String randomOperator() {
        List<EmployeeEntity> employees = employeeRepository.findByActiveTrueOrderByEmployeeNoAsc();
        if (employees.isEmpty()) {
            return "系統";
        }
        return employees.get(ThreadLocalRandom.current().nextInt(employees.size())).getName();
    }
}
