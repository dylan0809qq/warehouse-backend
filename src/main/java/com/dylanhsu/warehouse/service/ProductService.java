package com.dylanhsu.warehouse.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dylanhsu.warehouse.entity.LocationEntity;
import com.dylanhsu.warehouse.entity.ProductEntity;
import com.dylanhsu.warehouse.repository.LocationRepository;
import com.dylanhsu.warehouse.repository.ProductRepository;
import com.dylanhsu.warehouse.web.dto.ProductDtos.ProductRequest;
import com.dylanhsu.warehouse.web.dto.ProductDtos.ProductResponse;

/** 貨品主檔維護。回應會帶即時庫存統計，管理頁出庫時才知道最多能出幾件 */
@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;

    public ProductService(ProductRepository productRepository, LocationRepository locationRepository) {
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> list() {
        // 一次抓全部庫位，在記憶體彙總各貨品的庫存，避免每個貨品各查一次
        Map<Long, List<LocationEntity>> byProduct = locationRepository.findAllWithZoneAndProduct().stream()
                .filter(location -> location.getProduct() != null)
                .collect(Collectors.groupingBy(location -> location.getProduct().getId()));

        return productRepository.findAllByOrderBySkuAsc().stream()
                .map(product -> {
                    List<LocationEntity> holdings = byProduct.getOrDefault(product.getId(), List.of());
                    int totalQuantity = holdings.stream().mapToInt(LocationEntity::getQuantity).sum();
                    return ProductResponse.from(product, totalQuantity, holdings.size());
                })
                .toList();
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        String sku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySku(sku)) {
            throw new IllegalArgumentException("品號已存在：" + sku);
        }
        ProductEntity product = new ProductEntity(
                sku, request.name(), request.temperature(), request.capacityPerLocation());
        product.setPhoto(request.photo());
        return ProductResponse.from(productRepository.save(product), 0, 0);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("查無貨品 id=" + id));
        String sku = request.sku().trim().toUpperCase();
        if (!product.getSku().equals(sku) && productRepository.existsBySku(sku)) {
            throw new IllegalArgumentException("品號已存在：" + sku);
        }

        List<LocationEntity> holdings = locationRepository.findBySkuOrderByCode(product.getSku());
        int totalQuantity = holdings.stream().mapToInt(LocationEntity::getQuantity).sum();
        // 溫層決定貨能放哪些庫區；還有庫存時改溫層，帳上的貨就會躺在「不合法」的庫區裡
        if (!holdings.isEmpty() && product.getTemperature() != request.temperature()) {
            throw new IllegalArgumentException(
                    "貨品「%s」仍有庫存，請先全數出庫再變更溫層".formatted(product.getName()));
        }

        product.setSku(sku);
        product.setName(request.name());
        product.setTemperature(request.temperature());
        product.setCapacityPerLocation(request.capacityPerLocation());
        product.setPhoto(request.photo());
        return ProductResponse.from(product, totalQuantity, holdings.size());
    }

    @Transactional
    public void delete(Long id) {
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("查無貨品 id=" + id));
        if (locationRepository.countByProductId(id) > 0) {
            // 有庫存的貨品不給刪，逼使用者先出庫 —— 跟真實系統一樣保護資料一致性
            throw new IllegalArgumentException(
                    "貨品「%s」仍有庫存，請先全數出庫再刪除".formatted(product.getName()));
        }
        productRepository.delete(product);
    }
}
