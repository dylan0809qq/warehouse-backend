package com.dylanhsu.warehouse.model;

/** 庫區溫層。序列化成字串後要跟前端 warehouse.model.ts 的 union type 一致 */
public enum TemperatureZone {
    AMBIENT,
    CHILLED,
    FROZEN,
}
