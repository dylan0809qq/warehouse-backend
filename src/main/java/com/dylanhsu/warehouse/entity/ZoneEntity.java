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
 * 庫區（可透過 CRUD API 客製）。
 *
 * 建立庫區時會自動展開 rows × cols × levels 個庫位（LocationEntity），
 * 前端 3D 場景照著 originX / originZ 把它畫在對應的位置。
 *
 * 欄位名刻意避開 SQL 保留字：ROWS / LEVEL 在 H2 是關鍵字，
 * 所以資料庫欄位取名 rack_rows / rack_cols / rack_levels。
 */
@Entity
@Table(name = "zones")
public class ZoneEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 庫區代碼，例如 A、B。是庫位編號的第一段，全倉唯一 */
    @Column(nullable = false, unique = true, length = 4)
    private String code;

    @Column(nullable = false, length = 40)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TemperatureZone temperature;

    /** 幾排貨架 */
    @Column(name = "rack_rows", nullable = false)
    private int rows;

    /** 每排幾個位置 */
    @Column(name = "rack_cols", nullable = false)
    private int cols;

    /** 貨架幾層 */
    @Column(name = "rack_levels", nullable = false)
    private int levels;

    /** 3D 場景的平面座標（公尺） */
    @Column(name = "origin_x", nullable = false)
    private double originX;

    @Column(name = "origin_z", nullable = false)
    private double originZ;

    /** 現場照片（Data URL，前端縮圖後直接存 DB） */
    @Lob
    @Column(name = "photo")
    private String photo;

    protected ZoneEntity() {
        // JPA 需要無參數建構子
    }

    public ZoneEntity(String code, String name, TemperatureZone temperature,
            int rows, int cols, int levels, double originX, double originZ) {
        this.code = code;
        this.name = name;
        this.temperature = temperature;
        this.rows = rows;
        this.cols = cols;
        this.levels = levels;
        this.originX = originX;
        this.originZ = originZ;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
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

    public int getRows() {
        return rows;
    }

    public void setRows(int rows) {
        this.rows = rows;
    }

    public int getCols() {
        return cols;
    }

    public void setCols(int cols) {
        this.cols = cols;
    }

    public int getLevels() {
        return levels;
    }

    public void setLevels(int levels) {
        this.levels = levels;
    }

    public double getOriginX() {
        return originX;
    }

    public void setOriginX(double originX) {
        this.originX = originX;
    }

    public double getOriginZ() {
        return originZ;
    }

    public void setOriginZ(double originZ) {
        this.originZ = originZ;
    }

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }
}
