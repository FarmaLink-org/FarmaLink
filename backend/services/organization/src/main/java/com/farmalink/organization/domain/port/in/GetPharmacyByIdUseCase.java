package com.farmalink.organization.domain.port.in;

import com.farmalink.organization.domain.model.Pharmacy;
import java.util.Optional;
import java.util.UUID;

public interface GetPharmacyByIdUseCase {
    Optional<Pharmacy> getPharmacyById(UUID id);
}