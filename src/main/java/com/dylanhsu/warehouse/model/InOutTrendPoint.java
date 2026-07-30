package com.dylanhsu.warehouse.model;

/** 24 小時出入庫趨勢的單一時間點。hour 格式 "08:00" */
public record InOutTrendPoint(
        String hour,
        int inboundQty,
        int outboundQty,
        int orderCount) {
}
