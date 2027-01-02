package com.farmalink.catalog.infrastructure.config;

import com.farmalink.catalog.application.service.ProductCatalogService;
import com.farmalink.catalog.domain.port.in.ProductCatalogUseCase;
import com.farmalink.catalog.domain.port.out.ProductRepositoryPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HexagonalWiringConfig {

    @Bean
    public ProductCatalogUseCase productCatalogUseCase(ProductRepositoryPort repository) {
        return new ProductCatalogService(repository);
    }
}
