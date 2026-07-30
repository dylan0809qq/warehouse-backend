package com.dylanhsu.warehouse.model;

/** 揀貨效率排行的一列 */
public record PickingPerformance(
        String operator,
        String device,
        int linesPerHour,
        double accuracy) {
}
