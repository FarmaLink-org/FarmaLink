package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import java.util.Optional;

public class PurchasePersistenceAdapter implements PurchaseRepositoryPort {

    private final SpringDataConsumptionRepository repository;

    public PurchasePersistenceAdapter(SpringDataConsumptionRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsById(String id) {
        return repository.existsById(id);
    }

    @Override
    public Purchase save(Purchase purchase) {
        return repository.save(ConsumptionEntity.fromDomain(purchase)).toDomain();
    }

    @Override
    public Optional<Purchase> findById(String id) {
        return repository.findById(id).map(ConsumptionEntity::toDomain);
    }
}
