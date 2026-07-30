package com.dylanhsu.warehouse.web.dto;

import com.dylanhsu.warehouse.entity.ProductEntity;
import com.dylanhsu.warehouse.model.TemperatureZone;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 貨品主檔 CRUD 的請求 / 回應資料 */
public final class ProductDtos {

    private ProductDtos() {
    }

    public record ProductRequest(
            @NotBlank @Pattern(regexp = "SKU-\\d{4}", message = "品號格式須為 SKU-4 位數字，例如 SKU-1001")
            String sku,
            @NotBlank @Size(max = 60)
            String name,
            @NotNull
            TemperatureZone temperature,
            @Min(1) @Max(999)
            int capacityPerLocation,
            /** 貨品照片（Data URL），可為 null */
            @Size(max = 500_000, message = "照片過大，請重新選擇")
            String photo) {
    }

    /** 回應多帶即時庫存統計（總件數、佔用庫位數） */
    public record ProductResponse(
            Long id,
            String sku,
            String name,
            TemperatureZone temperature,
            int capacityPerLocation,
            int totalQuantity,
            int locationCount,
            String photo) {

        public static ProductResponse from(ProductEntity product, int totalQuantity, int locationCount) {
            return new ProductResponse(
                    product.getId(), product.getSku(), product.getName(),
                    product.getTemperature(), product.getCapacityPerLocation(),
                    totalQuantity, locationCount, product.getPhoto());
        }
    }
}
