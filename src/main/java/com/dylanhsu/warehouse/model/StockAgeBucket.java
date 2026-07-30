package com.dylanhsu.warehouse.model;

/** 庫齡分布的一個區間 */
public record StockAgeBucket(
        String label,
        int skuCount,
        int quantity,
        double amount,
        boolean slowMoving) {
}
