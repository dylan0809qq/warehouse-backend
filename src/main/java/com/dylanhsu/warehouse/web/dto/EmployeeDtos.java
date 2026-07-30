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
            boolean active,
            /** 大頭照（Data URL），可為 null */
            @Size(max = 500_000, message = "照片過大，請重新選擇")
            String photo) {
    }

    public record EmployeeResponse(
            Long id,
            String employeeNo,
            String name,
            EmployeeRole role,
            boolean active,
            String photo) {

        public static EmployeeResponse from(EmployeeEntity employee) {
            return new EmployeeResponse(
                    employee.getId(), employee.getEmployeeNo(), employee.getName(),
                    employee.getRole(), employee.isActive(), employee.getPhoto());
        }
    }
}
