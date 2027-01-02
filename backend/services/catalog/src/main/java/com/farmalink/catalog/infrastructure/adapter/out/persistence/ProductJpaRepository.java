package com.farmalink.catalog.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProductJpaRepository
        extends JpaRepository<ProductEntity, String>, JpaSpecificationExecutor<ProductEntity> {
}
