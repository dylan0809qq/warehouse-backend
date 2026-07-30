package com.dylanhsu.warehouse.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dylanhsu.warehouse.entity.EmployeeEntity;

public interface EmployeeRepository extends JpaRepository<EmployeeEntity, Long> {

    boolean existsByEmployeeNo(String employeeNo);

    List<EmployeeEntity> findByActiveTrueOrderByEmployeeNoAsc();

    List<EmployeeEntity> findAllByOrderByEmployeeNoAsc();
}
