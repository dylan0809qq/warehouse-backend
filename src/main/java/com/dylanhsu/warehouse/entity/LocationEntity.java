package com.dylanhsu.warehouse.entity;

import com.dylanhsu.warehouse.model.LocationStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * 庫位——倉庫裡真實存在的一格儲位，也是庫存的最小單位。
 *
 * 這張表是整個系統的核心狀態：入庫上架、出庫揀貨改的都是它，
 * 大屏 3D 場景的每一格顏色也是從這裡讀出來的。
 * 庫位由庫區建立時自動展開，不提供單獨的 CRUD。
 */
@Entity
@Table(name = "locations")
public class LocationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 庫位編號，四段式：庫區-排-位-層，例如 A-02-05-3 */
    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private ZoneEntity zone;

    /** ROW / LEVEL 是 SQL 保留字，欄位名加 _no 避開 */
    @Column(name = "row_no", nullable = false)
    private int rowNo;

    @Column(name = "col_no", nullable = false)
    private int colNo;

    @Column(name = "level_no", nullable = false)
    private int levelNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private LocationStatus status = LocationStatus.EMPTY;

    /** 目前存放的貨品，空庫位為 null */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private ProductEntity product;

    /** 目前存放件數 */
    @Column(nullable = false)
    private int quantity;

    protected LocationEntity() {
    }

    public LocationEntity(String code, ZoneEntity zone, int rowNo, int colNo, int levelNo) {
        this.code = code;
        this.zone = zone;
        this.rowNo = rowNo;
        this.colNo = colNo;
        this.levelNo = levelNo;
    }

    /** 依目前數量與貨品滿載量重算庫位狀態，改完庫存一定要呼叫 */
    public void refreshStatus() {
        if (product == null || quantity <= 0) {
            product = null;
            quantity = 0;
            status = LocationStatus.EMPTY;
        } else if (quantity >= product.getCapacityPerLocation()) {
            status = LocationStatus.FULL;
        } else {
            status = LocationStatus.PARTIAL;
        }
    }

    /** 裝載率（%），大屏 3D 用它決定畫幾箱貨 */
    public int fillRate() {
        if (product == null || product.getCapacityPerLocation() <= 0) {
            return 0;
        }
        return Math.min(100, Math.round(quantity * 100f / product.getCapacityPerLocation()));
    }

    /** 還能再放幾件 */
    public int freeCapacity() {
        if (product == null) {
            return 0;
        }
        return Math.max(0, product.getCapacityPerLocation() - quantity);
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public ZoneEntity getZone() {
        return zone;
    }

    public int getRowNo() {
        return rowNo;
    }

    public int getColNo() {
        return colNo;
    }

    public int getLevelNo() {
        return levelNo;
    }

    public LocationStatus getStatus() {
        return status;
    }

    public void setStatus(LocationStatus status) {
        this.status = status;
    }

    public ProductEntity getProduct() {
        return product;
    }

    public void setProduct(ProductEntity product) {
        this.product = product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
