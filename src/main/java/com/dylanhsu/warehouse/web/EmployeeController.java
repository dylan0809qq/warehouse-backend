package com.dylanhsu.warehouse.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.dylanhsu.warehouse.service.DashboardService;
import com.dylanhsu.warehouse.service.EmployeeService;
import com.dylanhsu.warehouse.web.dto.EmployeeDtos.EmployeeRequest;
import com.dylanhsu.warehouse.web.dto.EmployeeDtos.EmployeeResponse;

import jakarta.validation.Valid;

/** 作業人員 CRUD API */
@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final DashboardService dashboardService;

    public EmployeeController(EmployeeService employeeService, DashboardService dashboardService) {
        this.employeeService = employeeService;
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public List<EmployeeResponse> list() {
        return employeeService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse create(@Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse response = employeeService.create(request);
        dashboardService.rebuildAndBroadcast();
        return response;
    }

    @PutMapping("/{id}")
    public EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse response = employeeService.update(id, request);
        dashboardService.rebuildAndBroadcast();
        return response;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        employeeService.delete(id);
        dashboardService.rebuildAndBroadcast();
    }
}
