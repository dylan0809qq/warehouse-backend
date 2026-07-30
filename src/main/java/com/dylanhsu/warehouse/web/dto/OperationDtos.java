package com.dylanhsu.warehouse.web.dto;

import java.time.format.DateTimeFormatter;
import java.util.List;

import com.dylanhsu.warehouse.entity.OperationLogEntity;
import com.dylanhsu.warehouse.entity.OperationType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 出入庫作業的請求 / 回應資料 */
public final class OperationDtos {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("MM/dd HH:mm:ss");

    private OperationDtos() {
    }

    /** 入庫上架 / 出庫揀貨共用的請求 */
    public record OperationRequest(
            @NotBlank
            String sku,
            @Min(1) @Max(9999)
            int quantity,
            /** 經手人，可不填（例如用 API 測試時），預設記「系統」 */
            @Size(max = 30)
            String operator) {
    }

    /** 一筆作業動到的其中一個庫位 */
    public record Placement(String locationCode, int quantity) {
    }

    /** 作業完成的回覆：貨放到哪裡去了 / 從哪裡揀出來的 */
    public record OperationResult(
            OperationType type,
            String sku,
            String productName,
            int quantity,
            List<Placement> placements,
            String operator,
            String time) {
    }

    /** 作業紀錄清單的一列 */
    public record OperationLogResponse(
            Long id,
            String time,
            OperationType type,
            String sku,
            String productName,
            int quantity,
            String locationCodes,
            String operator) {

        public static OperationLogResponse from(OperationLogEntity log) {
            return new OperationLogResponse(
                    log.getId(),
                    log.getCreatedAt().format(TIME_FORMAT),
                    log.getType(),
                    log.getSku(),
                    log.getProductName(),
                    log.getQuantity(),
                    log.getLocationCodes(),
                    log.getOperator());
        }
    }
}
