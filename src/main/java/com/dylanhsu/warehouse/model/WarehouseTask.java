package com.dylanhsu.warehouse.model;

/** 作業即時工單。startTime 格式 HH:mm */
public record WarehouseTask(
        String taskNo,
        TaskType type,
        String zoneCode,
        String operator,
        String device,
        String startTime,
        int progress,
        int elapsedMinutes,
        TaskStatus status) {
}
