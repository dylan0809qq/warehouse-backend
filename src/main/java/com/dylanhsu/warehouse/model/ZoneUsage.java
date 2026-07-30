package com.dylanhsu.warehouse.model;

/** 庫區庫容使用率 */
public record ZoneUsage(
        String zoneCode,
        String zoneName,
        TemperatureZone temperature,
        int usedLocations,
        int totalLocations,
        double usageRate) {
}
