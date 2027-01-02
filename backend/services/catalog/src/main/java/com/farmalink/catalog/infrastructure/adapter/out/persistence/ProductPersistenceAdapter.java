package com.farmalink.catalog.infrastructure.adapter.out.persistence;

import com.farmalink.catalog.domain.model.PageResult;
import com.farmalink.catalog.domain.model.Product;
import com.farmalink.catalog.domain.model.ProductFilter;
import com.farmalink.catalog.domain.port.out.ProductRepositoryPort;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class ProductPersistenceAdapter implements ProductRepositoryPort {

    private final ProductJpaRepository repository;

    public ProductPersistenceAdapter(ProductJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public PageResult<Product> search(ProductFilter filter, int page, int size) {
        Page<ProductEntity> result = repository.findAll(
                matching(filter), PageRequest.of(page, size, Sort.by("name", "id")));
        return new PageResult<>(
                result.getContent().stream().map(ProductEntity::toDomain).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }

    @Override
    public Optional<Product> findById(String id) {
        return repository.findById(id).map(ProductEntity::toDomain);
    }

    @Override
    public Product save(Product product) {
        return repository.save(ProductEntity.fromDomain(product)).toDomain();
    }

    private static Specification<ProductEntity> matching(ProductFilter filter) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.pharmacyId() != null) {
                predicates.add(builder.equal(root.get("pharmacyId"), filter.pharmacyId()));
            }
            if (filter.category() != null) {
                predicates.add(builder.equal(root.get("category"), filter.category()));
            }
            if (filter.active() != null) {
                predicates.add(builder.equal(root.get("active"), filter.active()));
            }
            if (filter.text() != null) {
                String pattern = "%" + filter.text().toLowerCase(Locale.ROOT) + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("name")), pattern),
                        builder.like(builder.lower(root.get("sku")), pattern)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
