package com.dylanhsu.warehouse.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.dylanhsu.warehouse.model.DashboardSnapshot;
import com.dylanhsu.warehouse.service.DashboardService;
import com.dylanhsu.warehouse.service.SnapshotBroadcaster;

/**
 * 大屏資料 API。
 *
 * 前端的取數策略是「先 GET 一次畫第一幀，再開 SSE 收後續更新」：
 * - GET /api/dashboard/snapshot  拿當前完整快照
 * - GET /api/dashboard/stream    SSE 串流，之後每次資料變動收到一筆 snapshot 事件
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final SnapshotBroadcaster broadcaster;

    public DashboardController(DashboardService dashboardService, SnapshotBroadcaster broadcaster) {
        this.dashboardService = dashboardService;
        this.broadcaster = broadcaster;
    }

    /** 當前完整快照（大屏載入時的第一幀） */
    @GetMapping("/snapshot")
    public DashboardSnapshot snapshot() {
        return dashboardService.snapshot();
    }

    /**
     * SSE 即時串流。
     *
     * 回傳 SseEmitter 之後這條 HTTP 連線會一直開著，
     * 之後每次快照重建（排程 tick、CRUD、出入庫）都往裡面寫一筆 event。
     * 連上來先立刻送一次當前快照，前端不用空等下一拍。
     */
    @GetMapping("/stream")
    public SseEmitter stream() {
        SseEmitter emitter = broadcaster.register();
        broadcaster.sendTo(emitter, dashboardService.snapshot());
        return emitter;
    }
}
