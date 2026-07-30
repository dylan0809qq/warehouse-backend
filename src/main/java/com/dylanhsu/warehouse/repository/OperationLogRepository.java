package com.dylanhsu.warehouse.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dylanhsu.warehouse.entity.OperationLogEntity;
import com.dylanhsu.warehouse.entity.OperationType;

public interface OperationLogRepository extends JpaRepository<OperationLogEntity, Long> {

    List<OperationLogEntity> findTop50ByOrderByCreatedAtDesc();

    /** 今日彙總用：拿今天 0 點以後的全部紀錄，趨勢圖與 KPI 在記憶體裡分組 */
    List<OperationLogEntity> findByCreatedAtAfter(LocalDateTime after);

    long countByTypeAndCreatedAtAfter(OperationType type, LocalDateTime after);
}
