package com.dylanhsu.warehouse.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.dylanhsu.warehouse.entity.LocationEntity;

public interface LocationRepository extends JpaRepository<LocationEntity, Long> {

    /**
     * 一次把庫位連同庫區、貨品抓齊。
     *
     * 大屏每 5 秒要重組一次快照，360 個庫位若靠 LAZY 載入
     * 會發出幾百條 N+1 查詢；join fetch 一條 SQL 全部帶回。
     */
    @Query("select l from LocationEntity l join fetch l.zone left join fetch l.product order by l.code")
    List<LocationEntity> findAllWithZoneAndProduct();

    /** 找存放某貨品的所有庫位（出庫揀貨、補放同品項用），依編號排序 = 先進先出的近似 */
    @Query("select l from LocationEntity l join fetch l.zone join fetch l.product p "
            + "where p.sku = :sku order by l.code")
    List<LocationEntity> findBySkuOrderByCode(String sku);

    List<LocationEntity> findByZoneId(Long zoneId);

    void deleteByZoneId(Long zoneId);

    long countByProductId(Long productId);
}
