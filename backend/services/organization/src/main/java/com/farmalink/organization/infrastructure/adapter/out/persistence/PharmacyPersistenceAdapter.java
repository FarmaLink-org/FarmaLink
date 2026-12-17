package com.farmalink.organization.infrastructure.adapter.out.persistence;

import com.farmalink.organization.domain.model.Pharmacy;
import com.farmalink.organization.domain.port.out.PharmacyQueryPort;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class PharmacyPersistenceAdapter implements PharmacyQueryPort {

    private final PharmacyRepository pharmacyRepository;

    public PharmacyPersistenceAdapter(PharmacyRepository pharmacyRepository) {
        this.pharmacyRepository = pharmacyRepository;
    }

    @Override
    public Optional<Pharmacy> findById(UUID id) {
        return pharmacyRepository.findById(id).map(PharmacyPersistenceAdapter::toDomain);
    }

    public static Pharmacy toDomain(PharmacyEntity entity) {
        return new Pharmacy(
                entity.getId(),
                entity.getTaxId(),
                entity.getLegalName(),
                entity.getTradeName(),
                entity.isActive()
        );
    }
}