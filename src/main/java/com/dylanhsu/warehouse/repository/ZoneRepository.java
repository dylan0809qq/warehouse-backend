package com.dylanhsu.warehouse.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dylanhsu.warehouse.entity.ZoneEntity;

public interface ZoneRepository extends JpaRepository<ZoneEntity, Long> {

    Optional<ZoneEntity> findByCode(String code);

    boolean existsByCode(String code);

    List<ZoneEntity> findAllByOrderByCodeAsc();
}
