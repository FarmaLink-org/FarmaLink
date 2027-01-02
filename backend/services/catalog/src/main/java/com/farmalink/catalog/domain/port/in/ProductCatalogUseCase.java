package com.farmalink.catalog.domain.port.in;

import com.farmalink.catalog.domain.model.PageResult;
import com.farmalink.catalog.domain.model.Product;
import com.farmalink.catalog.domain.model.ProductFilter;
import java.math.BigDecimal;

public interface ProductCatalogUseCase {

    PageResult<Product> search(ProductFilter filter, int page, int size);

    /** ownerPharmacyId null = sin restricción de farmacia. */
    Product get(String id, String ownerPharmacyId);

    Product updateInventory(String id, String ownerPharmacyId, BigDecimal price, int stock, boolean active);
}
