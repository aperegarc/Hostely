package com.platform.distributors;

import com.platform.catalog.Category;
import com.platform.catalog.CategoryRepository;
import com.platform.common.api.DomainException;
import com.platform.common.security.CurrentUser;
import com.platform.distributors.dto.CreateProductRequest;
import com.platform.distributors.dto.ProductResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/distributors/me/products")
@PreAuthorize("hasRole('DISTRIBUTOR')")
@Transactional
public class ProductController {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final DistributorService distributorService;
    private final CurrentUser currentUser;

    public ProductController(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            DistributorService distributorService,
            CurrentUser currentUser
    ) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.distributorService = distributorService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<ProductResponse> list() {
        Distributor distributor = distributorService.requireMine(currentUser.requireUserId());
        return productRepository.findByDistributorIdOrderByNameAsc(distributor.getId()).stream()
                .map(ProductResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody CreateProductRequest request) {
        Distributor distributor = distributorService.requireMine(currentUser.requireUserId());
        Category category = categoryRepository.findById(request.categoryId())
                .filter(Category::isActive)
                .orElseThrow(() -> DomainException.badRequest("Esa categoría no existe"));
        Product product = new Product();
        product.setDistributor(distributor);
        product.setCategory(category);
        product.setName(request.name().trim());
        product.setActive(true);
        productRepository.save(product);
        return ProductResponse.from(product);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        Distributor distributor = distributorService.requireMine(currentUser.requireUserId());
        Product product = productRepository.findById(id)
                .orElseThrow(() -> DomainException.notFound("Product not found"));
        if (!product.getDistributor().getId().equals(distributor.getId())) {
            throw DomainException.forbidden("No puedes cambiar el producto de otro distribuidor");
        }
        productRepository.delete(product);
    }
}
