package com.dylanhsu.warehouse.model;

/** 即時告警。time 格式 MM/dd HH:mm:ss */
public record WarehouseAlert(
        String id,
        String time,
        AlertLevel level,
        String zoneCode,
        String type,
        String message) {
}
