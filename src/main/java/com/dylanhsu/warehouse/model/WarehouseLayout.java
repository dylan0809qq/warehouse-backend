package com.dylanhsu.warehouse.model;

import java.util.List;

/** 整座倉庫 */
public record WarehouseLayout(
        String warehouseName,
        double temperature,
        double humidity,
        List<ZoneLayout> zones) {
}
