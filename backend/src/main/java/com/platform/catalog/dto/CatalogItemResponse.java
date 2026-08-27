package com.platform.catalog.dto;

import com.platform.catalog.Category;
import com.platform.catalog.EstablishmentType;

import java.util.UUID;

public record CatalogItemResponse(UUID id, String code, String name) {

    public static CatalogItemResponse from(Category category) {
        return new CatalogItemResponse(category.getId(), category.getCode(), category.getName());
    }

    public static CatalogItemResponse from(EstablishmentType type) {
        return new CatalogItemResponse(type.getId(), type.getCode(), type.getName());
    }
}
