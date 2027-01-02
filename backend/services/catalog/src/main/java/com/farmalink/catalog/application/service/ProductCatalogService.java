package com.farmalink.catalog.application.service;

import com.farmalink.catalog.domain.model.PageResult;
import com.farmalink.catalog.domain.model.Product;
import com.farmalink.catalog.domain.model.ProductFilter;
import com.farmalink.catalog.domain.port.in.ProductCatalogUseCase;
import com.farmalink.catalog.domain.port.out.ProductRepositoryPort;
import java.math.BigDecimal;

public class ProductCatalogService implements ProductCatalogUseCase {

    private static final int MAX_PAGE_SIZE = 100;

    private final ProductRepositoryPort repository;

    public ProductCatalogService(ProductRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public PageResult<Product> search(ProductFilter filter, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("page must be >= 0 and size between 1 and " + MAX_PAGE_SIZE);
        }
        return repository.search(filter, page, size);
    }

    @Override
    public Product get(String id, String ownerPharmacyId) {
        // Un producto de otra farmacia se responde como inexistente para no revelar su existencia.
        return repository.findById(id)
                .filter(product -> ownerPharmacyId == null || ownerPharmacyId.equals(product.pharmacyId()))
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    public Product updateInventory(String id, String ownerPharmacyId, BigDecimal price, int stock, boolean active) {
        return repository.save(get(id, ownerPharmacyId).withInventory(price, stock, active));
    }
}
