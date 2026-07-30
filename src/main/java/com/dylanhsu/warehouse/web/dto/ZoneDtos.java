package com.dylanhsu.warehouse.web.dto;

import com.dylanhsu.warehouse.entity.ZoneEntity;
import com.dylanhsu.warehouse.model.TemperatureZone;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 庫區 CRUD 的請求 / 回應資料。
 *
 * 進出 API 的一律用 DTO、不直接曝露 JPA entity ——
 * entity 帶著 Hibernate 的 lazy proxy，直接序列化容易踩雷，
 * 也讓 API 欄位跟資料庫欄位可以各自演進。
 */
public final class ZoneDtos {

    private ZoneDtos() {
    }

    /** 新增 / 修改庫區的請求。rows×cols×levels 會展開成庫位數，設了上限避免手滑打出十萬格 */
    public record ZoneRequest(
            @NotBlank @Pattern(regexp = "[A-Z]{1,3}", message = "庫區代碼須為 1~3 個大寫字母")
            String code,
            @NotBlank @Size(max = 40)
            String name,
            @NotNull
            TemperatureZone temperature,
            @Min(1) @Max(8)
            int rows,
            @Min(1) @Max(24)
            int cols,
            @Min(1) @Max(6)
            int levels,
            @Min(-60) @Max(60)
            double originX,
            @Min(-60) @Max(60)
            double originZ,
            /** 現場照片（Data URL），可為 null；前端已縮圖，這裡再設長度上限保險 */
            @Size(max = 500_000, message = "照片過大，請重新選擇")
            String photo) {
    }

    /** 回應用，多帶庫位統計 */
    public record ZoneResponse(
            Long id,
            String code,
            String name,
            TemperatureZone temperature,
            int rows,
            int cols,
            int levels,
            double originX,
            double originZ,
            int totalLocations,
            String photo) {

        public static ZoneResponse from(ZoneEntity zone) {
            return new ZoneResponse(
                    zone.getId(), zone.getCode(), zone.getName(), zone.getTemperature(),
                    zone.getRows(), zone.getCols(), zone.getLevels(),
                    zone.getOriginX(), zone.getOriginZ(),
                    zone.getRows() * zone.getCols() * zone.getLevels(),
                    zone.getPhoto());
        }
    }
}
