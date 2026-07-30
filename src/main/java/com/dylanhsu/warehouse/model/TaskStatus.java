package com.dylanhsu.warehouse.model;

/** 工單狀態：待處理 / 進行中 / 已完成 / 逾時 */
public enum TaskStatus {
    PENDING,
    RUNNING,
    DONE,
    DELAYED,
}
