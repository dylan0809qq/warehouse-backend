package com.dylanhsu.warehouse.model;

/**
 * 單一庫位。
 *
 * 庫位編號是倉儲的標準四段式：庫區-排-位-層，例如 A-02-05-3。
 * sku 在空庫位時是 null，序列化後前端拿到的也是 null（對應 string | null）。
 */
public record StorageLocation(
        String code,
        int row,
        int col,
        int level,
        LocationStatus status,
        int fillRate,
        String sku) {
}
