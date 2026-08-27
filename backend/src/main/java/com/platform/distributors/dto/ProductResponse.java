package com.platform.distributors.dto;

import com.platform.catalog.dto.CatalogItemResponse;
import com.platform.distributors.Product;

import java.util.UUID;

public record ProductResponse(UUID id, String name, boolean active, CatalogItemResponse category) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.isActive(),
                CatalogItemResponse.from(product.getCategory())
        );
    }
}
