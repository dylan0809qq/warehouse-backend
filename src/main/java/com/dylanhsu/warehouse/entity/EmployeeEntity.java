package com.dylanhsu.warehouse.entity;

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
 * 作業人員（可透過 CRUD API 客製）。
 *
 * 大屏上的「在線人員數」= 在職人員數；
 * 工單、揀貨排行的人名都從這張表抽，停用的人不會再被指派。
 */
@Entity
@Table(name = "employees")
public class EmployeeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 工號，全倉唯一，例如 EMP-001 */
    @Column(name = "employee_no", nullable = false, unique = true, length = 20)
    private String employeeNo;

    @Column(nullable = false, length = 30)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EmployeeRole role;

    /** 是否在職（false = 停用，不再指派工作） */
    @Column(nullable = false)
    private boolean active = true;

    /** 大頭照（Data URL，前端縮圖後直接存 DB） */
    @Lob
    @Column(name = "photo")
    private String photo;

    protected EmployeeEntity() {
    }

    public EmployeeEntity(String employeeNo, String name, EmployeeRole role, boolean active) {
        this.employeeNo = employeeNo;
        this.name = name;
        this.role = role;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public String getEmployeeNo() {
        return employeeNo;
    }

    public void setEmployeeNo(String employeeNo) {
        this.employeeNo = employeeNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public EmployeeRole getRole() {
        return role;
    }

    public void setRole(EmployeeRole role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }
}
