package com.dylanhsu.warehouse.model;

/** 訂單履約指標 */
public record FulfillmentMetric(
        double onTimeRate,
        double orderCycleHours,
        double pickAccuracy,
        int todayShipped,
        int todayTarget) {
}
