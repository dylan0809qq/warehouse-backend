package com.dylanhsu.warehouse.model;

import java.util.List;

/**
 * 一個庫區的立體配置。
 *
 * originX / originZ 是庫區在前端 3D 場景裡的原點座標（公尺），
 * 由後端統一下發，前端只負責照著畫 —— 倉庫改配置時不用改前端。
 */
public record ZoneLayout(
        String zoneCode,
        String zoneName,
        TemperatureZone temperature,
        int rows,
        int cols,
        int levels,
        double originX,
        double originZ,
        List<StorageLocation> locations) {
}
