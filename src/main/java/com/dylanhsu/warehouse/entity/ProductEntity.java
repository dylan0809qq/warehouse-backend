package com.dylanhsu.warehouse.entity;

import com.dylanhsu.warehouse.model.TemperatureZone;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

/**
 * 貨品主檔。
 *
 * temperature 是儲存溫層需求：入庫上架時系統只會把貨
 * 分配到溫層相符的庫區（冷凍水餃不會被放進常溫區）。
 */
@Entity
@Table(name = "products")
public class ProductEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 品號，全倉唯一，例如 SKU-1001 */
    @Column(nullable = false, unique = true, length = 20)
    private String sku;

    @Column(nullable = false, length = 60)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TemperatureZone temperature;

    /** 一個庫位最多放幾件（滿載量），裝載率 = 數量 / 滿載量 */
    @Column(name = "capacity_per_location", nullable = false)
    private int capacityPerLocation;

    /**
     * 貨品照片（Data URL）。
     * 前端先縮圖再上傳、直接存 DB —— 作品專案的簡化做法；
     * 正式系統應存物件儲存（S3/MinIO），DB 只留 URL。
     */
    @Lob
    @Column(name = "photo")
    private String photo;

    protected ProductEntity() {
    }

    public ProductEntity(String sku, String name, TemperatureZone temperature, int capacityPerLocation) {
        this.sku = sku;
        this.name = name;
        this.temperature = temperature;
        this.capacityPerLocation = capacityPerLocation;
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public TemperatureZone getTemperature() {
        return temperature;
    }

    public void setTemperature(TemperatureZone temperature) {
        this.temperature = temperature;
    }

    public int getCapacityPerLocation() {
        return capacityPerLocation;
    }

    public void setCapacityPerLocation(int capacityPerLocation) {
        this.capacityPerLocation = capacityPerLocation;
    }

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }
}
