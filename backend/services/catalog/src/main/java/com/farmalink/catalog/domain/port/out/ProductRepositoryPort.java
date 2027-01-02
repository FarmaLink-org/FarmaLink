package com.farmalink.catalog.domain.port.out;

import com.farmalink.catalog.domain.model.PageResult;
import com.farmalink.catalog.domain.model.Product;
import com.farmalink.catalog.domain.model.ProductFilter;
import java.util.Optional;

public interface ProductRepositoryPort {

    PageResult<Product> search(ProductFilter filter, int page, int size);

    Optional<Product> findById(String id);

    Product save(Product product);
}
