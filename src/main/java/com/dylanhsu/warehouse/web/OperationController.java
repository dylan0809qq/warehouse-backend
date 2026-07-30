package com.dylanhsu.warehouse.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dylanhsu.warehouse.repository.OperationLogRepository;
import com.dylanhsu.warehouse.service.DashboardService;
import com.dylanhsu.warehouse.service.OperationService;
import com.dylanhsu.warehouse.web.dto.OperationDtos.OperationLogResponse;
import com.dylanhsu.warehouse.web.dto.OperationDtos.OperationRequest;
import com.dylanhsu.warehouse.web.dto.OperationDtos.OperationResult;

import jakarta.validation.Valid;

/**
 * 出入庫作業 API。
 *
 * - POST /api/operations/inbound  入庫上架（系統自動選位，回覆放到了哪些庫位）
 * - POST /api/operations/outbound 出庫揀貨（先進先出，回覆從哪些庫位揀）
 * - GET  /api/operations/logs     最近 50 筆作業紀錄
 */
@RestController
@RequestMapping("/api/operations")
public class OperationController {

    private final OperationService operationService;
    private final OperationLogRepository logRepository;
    private final DashboardService dashboardService;

    public OperationController(
            OperationService operationService,
            OperationLogRepository logRepository,
            DashboardService dashboardService) {
        this.operationService = operationService;
        this.logRepository = logRepository;
        this.dashboardService = dashboardService;
    }

    @PostMapping("/inbound")
    public OperationResult inbound(@Valid @RequestBody OperationRequest request) {
        OperationResult result = operationService.inbound(
                request.sku(), request.quantity(), request.operator());
        dashboardService.rebuildAndBroadcast();
        return result;
    }

    @PostMapping("/outbound")
    public OperationResult outbound(@Valid @RequestBody OperationRequest request) {
        OperationResult result = operationService.outbound(
                request.sku(), request.quantity(), request.operator());
        dashboardService.rebuildAndBroadcast();
        return result;
    }

    @GetMapping("/logs")
    public List<OperationLogResponse> logs() {
        return logRepository.findTop50ByOrderByCreatedAtDesc().stream()
                .map(OperationLogResponse::from)
                .toList();
    }
}
