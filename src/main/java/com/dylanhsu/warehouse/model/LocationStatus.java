package com.dylanhsu.warehouse.model;

/** 庫位狀態：空 / 半滿 / 滿載 / 鎖定（盤點中或待檢） */
public enum LocationStatus {
    EMPTY,
    PARTIAL,
    FULL,
    LOCKED,
}
