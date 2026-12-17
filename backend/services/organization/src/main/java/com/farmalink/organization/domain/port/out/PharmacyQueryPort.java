package com.farmalink.organization.domain.port.out;

import com.farmalink.organization.domain.model.Pharmacy;
import java.util.Optional;
import java.util.UUID;

public interface PharmacyQueryPort {
    Optional<Pharmacy> findById(UUID id);
}