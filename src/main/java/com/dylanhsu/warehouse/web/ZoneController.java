package com.dylanhsu.warehouse.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.dylanhsu.warehouse.service.DashboardService;
import com.dylanhsu.warehouse.service.ZoneService;
import com.dylanhsu.warehouse.web.dto.ZoneDtos.ZoneRequest;
import com.dylanhsu.warehouse.web.dto.ZoneDtos.ZoneResponse;

import jakarta.validation.Valid;

/**
 * 庫區 CRUD API。
 *
 * 每個寫入操作結束都呼叫 rebuildAndBroadcast()：
 * 大屏靠 SSE 收更新，你按下「新增庫區」的下一秒，
 * 所有開著的大屏 3D 場景就會多出那一片貨架。
 */
@RestController
@RequestMapping("/api/zones")
public class ZoneController {

    private final ZoneService zoneService;
    private final DashboardService dashboardService;

    public ZoneController(ZoneService zoneService, DashboardService dashboardService) {
        this.zoneService = zoneService;
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public List<ZoneResponse> list() {
        return zoneService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ZoneResponse create(@Valid @RequestBody ZoneRequest request) {
        ZoneResponse response = zoneService.create(request);
        dashboardService.rebuildAndBroadcast();
        return response;
    }

    @PutMapping("/{id}")
    public ZoneResponse update(@PathVariable Long id, @Valid @RequestBody ZoneRequest request) {
        ZoneResponse response = zoneService.update(id, request);
        dashboardService.rebuildAndBroadcast();
        return response;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        zoneService.delete(id);
        dashboardService.rebuildAndBroadcast();
    }
}
