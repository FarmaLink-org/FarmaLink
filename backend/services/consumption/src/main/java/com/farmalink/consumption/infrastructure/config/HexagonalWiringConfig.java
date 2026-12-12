package com.farmalink.consumption.infrastructure.config;

import com.farmalink.consumption.application.service.ConsumptionPurchaseService;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.PurchasePersistenceAdapter;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.SpringDataConsumptionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HexagonalWiringConfig {

    @Bean
    public PurchaseRepositoryPort purchaseRepositoryPort(SpringDataConsumptionRepository repository) {
        return new PurchasePersistenceAdapter(repository);
    }

    @Bean
    public ConsumptionPurchaseService consumptionPurchaseService(PurchaseRepositoryPort purchaseRepositoryPort) {
        return new ConsumptionPurchaseService(purchaseRepositoryPort);
    }
}
