package com.dylanhsu.warehouse.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dylanhsu.warehouse.entity.EmployeeEntity;
import com.dylanhsu.warehouse.repository.EmployeeRepository;
import com.dylanhsu.warehouse.web.dto.EmployeeDtos.EmployeeRequest;
import com.dylanhsu.warehouse.web.dto.EmployeeDtos.EmployeeResponse;

/** 作業人員維護 */
@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> list() {
        return employeeRepository.findAllByOrderByEmployeeNoAsc().stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        if (employeeRepository.existsByEmployeeNo(request.employeeNo())) {
            throw new IllegalArgumentException("工號已存在：" + request.employeeNo());
        }
        EmployeeEntity employee = new EmployeeEntity(
                request.employeeNo(), request.name(), request.role(), request.active());
        employee.setPhoto(request.photo());
        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        EmployeeEntity employee = employeeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("查無人員 id=" + id));
        if (!employee.getEmployeeNo().equals(request.employeeNo())
                && employeeRepository.existsByEmployeeNo(request.employeeNo())) {
            throw new IllegalArgumentException("工號已存在：" + request.employeeNo());
        }
        employee.setEmployeeNo(request.employeeNo());
        employee.setName(request.name());
        employee.setRole(request.role());
        employee.setActive(request.active());
        employee.setPhoto(request.photo());
        return EmployeeResponse.from(employee);
    }

    @Transactional
    public void delete(Long id) {
        if (!employeeRepository.existsById(id)) {
            throw new IllegalArgumentException("查無人員 id=" + id);
        }
        employeeRepository.deleteById(id);
    }
}
