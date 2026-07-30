package com.dylanhsu.warehouse.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 倉儲作業紀錄——每一筆入庫 / 出庫都留一條。
 *
 * 大屏的「今日進/出貨單數」與「24 小時出入庫趨勢」
 * 都是對這張表做時間彙總算出來的，不是隨機數字。
 */
@Entity
@Table(name = "operation_logs")
public class OperationLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private OperationType type;

    @Column(nullable = false, length = 20)
    private String sku;

    @Column(name = "product_name", nullable = false, length = 60)
    private String productName;

    @Column(nullable = false)
    private int quantity;

    /** 動到的庫位編號，逗號串接，例如 "A-02-05-3(40), A-02-06-1(20)" */
    @Column(name = "location_codes", nullable = false, length = 500)
    private String locationCodes;

    /** 經手人 */
    @Column(nullable = false, length = 30)
    private String operator;

    protected OperationLogEntity() {
    }

    public OperationLogEntity(LocalDateTime createdAt, OperationType type, String sku,
            String productName, int quantity, String locationCodes, String operator) {
        this.createdAt = createdAt;
        this.type = type;
        this.sku = sku;
        this.productName = productName;
        this.quantity = quantity;
        this.locationCodes = locationCodes;
        this.operator = operator;
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public OperationType getType() {
        return type;
    }

    public String getSku() {
        return sku;
    }

    public String getProductName() {
        return productName;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getLocationCodes() {
        return locationCodes;
    }

    public String getOperator() {
        return operator;
    }
}
