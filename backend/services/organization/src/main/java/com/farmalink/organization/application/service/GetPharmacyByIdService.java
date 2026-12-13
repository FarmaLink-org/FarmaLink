package com.farmalink.organization.application.service;

import com.farmalink.organization.domain.model.Pharmacy;
import com.farmalink.organization.domain.port.in.GetPharmacyByIdUseCase;
import com.farmalink.organization.domain.port.out.PharmacyQueryPort;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class GetPharmacyByIdService implements GetPharmacyByIdUseCase {

    private final PharmacyQueryPort pharmacyQueryPort;

    public GetPharmacyByIdService(PharmacyQueryPort pharmacyQueryPort) {
        this.pharmacyQueryPort = Objects.requireNonNull(pharmacyQueryPort, "pharmacyQueryPort must not be null");
    }

    @Override
    public Optional<Pharmacy> getPharmacyById(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return pharmacyQueryPort.findById(id);
    }
}