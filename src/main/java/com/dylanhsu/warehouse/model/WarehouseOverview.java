package com.dylanhsu.warehouse.model;

/**
 * 倉庫概況 KPI。
 *
 * 用 record 而不是 class：欄位不可變、自帶建構子與 getter，
 * Jackson 會把元件名稱直接序列化成 JSON 欄位（camelCase），
 * 跟前端 warehouse.model.ts 的 interface 一一對應。
 */
public record WarehouseOverview(
        int totalLocations,
        int usedLocations,
        double vacancyRate,
        int inboundOrders,
        int outboundOrders,
        int activeTasks,
        int activeWorkers,
        int delayedOrders) {
}
