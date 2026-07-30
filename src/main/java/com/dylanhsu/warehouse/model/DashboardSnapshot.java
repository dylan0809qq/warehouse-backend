package com.dylanhsu.warehouse.model;

import java.util.List;

/**
 * 大屏的完整資料快照，一次帶齊所有面板需要的數字。
 *
 * 真實系統通常會拆成多支 API（更新頻率不同、payload 才不會肥），
 * 這裡包成一包是配合大屏「整頁 5 秒刷新一次」的顯示模式，
 * 也讓 SSE 推播只需要一種事件型別。
 */
public record DashboardSnapshot(
        String updatedAt,
        WarehouseOverview overview,
        List<ZoneUsage> zoneUsages,
        List<WarehouseAlert> alerts,
        WarehouseLayout layout,
        List<WarehouseTask> tasks,
        List<InOutTrendPoint> trend,
        List<PickingPerformance> pickingRank,
        FulfillmentMetric fulfillment,
        List<StockAgeBucket> stockAges) {
}
