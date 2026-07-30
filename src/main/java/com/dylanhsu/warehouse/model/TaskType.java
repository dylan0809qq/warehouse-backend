package com.dylanhsu.warehouse.model;

/** 作業類型：上架 / 揀貨 / 盤點 / 移倉 / 補貨 */
public enum TaskType {
    PUTAWAY,
    PICKING,
    COUNT,
    MOVE,
    REPLENISH,
}
