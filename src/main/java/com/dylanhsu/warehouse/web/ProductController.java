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
import com.dylanhsu.warehouse.service.ProductService;
import com.dylanhsu.warehouse.web.dto.ProductDtos.ProductRequest;
import com.dylanhsu.warehouse.web.dto.ProductDtos.ProductResponse;

import jakarta.validation.Valid;

/** 貨品主檔 CRUD API。回應帶即時庫存統計（出庫前先看得到能出多少） */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final DashboardService dashboardService;

    public ProductController(ProductService productService, DashboardService dashboardService) {
        this.productService = productService;
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public List<ProductResponse> list() {
        return productService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request) {
        return productService.create(request);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        ProductResponse response = productService.update(id, request);
        // 滿載量改了會影響大屏上的裝載率，重組快照推給所有大屏
        dashboardService.rebuildAndBroadcast();
        return response;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        productService.delete(id);
    }
}
