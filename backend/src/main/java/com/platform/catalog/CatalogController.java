package com.platform.catalog;

import com.platform.catalog.dto.CatalogItemResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogController {

    private final CategoryRepository categoryRepository;
    private final EstablishmentTypeRepository establishmentTypeRepository;

    public CatalogController(
            CategoryRepository categoryRepository,
            EstablishmentTypeRepository establishmentTypeRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.establishmentTypeRepository = establishmentTypeRepository;
    }

    @GetMapping("/categories")
    public List<CatalogItemResponse> categories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(CatalogItemResponse::from)
                .toList();
    }

    @GetMapping("/establishment-types")
    public List<CatalogItemResponse> establishmentTypes() {
        return establishmentTypeRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(CatalogItemResponse::from)
                .toList();
    }
}
