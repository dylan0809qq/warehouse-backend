package com.dylanhsu.warehouse.web.dto;

import com.dylanhsu.warehouse.entity.EmployeeEntity;
import com.dylanhsu.warehouse.entity.EmployeeRole;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 人員 CRUD 的請求 / 回應資料 */
public final class EmployeeDtos {

    private EmployeeDtos() {
    }

    public record EmployeeRequest(
            @NotBlank @Size(max = 20)
            String employeeNo,
            @NotBlank @Size(max = 30)
            String name,
            @NotNull
            EmployeeRole role,
            boolean active) {
    }

    public record EmployeeResponse(
            Long id,
            String employeeNo,
            String name,
            EmployeeRole role,
            boolean active) {

        public static EmployeeResponse from(EmployeeEntity employee) {
            return new EmployeeResponse(
                    employee.getId(), employee.getEmployeeNo(), employee.getName(),
                    employee.getRole(), employee.isActive());
        }
    }
}
