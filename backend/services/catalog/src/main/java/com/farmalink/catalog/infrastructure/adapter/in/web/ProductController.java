package com.farmalink.catalog.infrastructure.adapter.in.web;

import com.farmalink.catalog.domain.model.Product;
import com.farmalink.catalog.domain.model.ProductFilter;
import com.farmalink.catalog.domain.port.in.ProductCatalogUseCase;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/catalog/products")
public class ProductController {

    private final ProductCatalogUseCase catalog;

    public ProductController(ProductCatalogUseCase catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PHARMACY','ADMIN')")
    public PageResponse<Product> search(
            @RequestParam(name = "pharmacyId", required = false) String pharmacyId,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "q", required = false) String text,
            @RequestParam(name = "active", required = false) Boolean active,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            Authentication authentication
    ) {
        ProductFilter filter = new ProductFilter(
                CallerScope.pharmacyFilter(authentication, pharmacyId),
                blankToNull(category),
                blankToNull(text),
                active);
        return PageResponse.from(catalog.search(filter, page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('PHARMACY','ADMIN')")
    public Product get(@PathVariable("id") String id, Authentication authentication) {
        return catalog.get(id, CallerScope.pharmacyFilter(authentication, null));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PHARMACY')")
    public Product update(
            @PathVariable("id") String id,
            @Valid @RequestBody UpdateProductRequest request,
            Authentication authentication
    ) {
        return catalog.updateInventory(
                id,
                CallerScope.pharmacyFilter(authentication, null),
                request.price(),
                request.stock(),
                request.active());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
