package com.farmalink.organization.infrastructure.adapter.in.web;

import com.farmalink.organization.domain.model.Pharmacy;
import java.util.UUID;

public record PharmacyResponseDto(
        UUID id,
        String taxId,
        String legalName,
        String tradeName,
        boolean active
) {
    public static PharmacyResponseDto fromDomain(Pharmacy pharmacy) {
        return new PharmacyResponseDto(
                pharmacy.id(),
                pharmacy.taxId(),
                pharmacy.legalName(),
                pharmacy.tradeName(),
                pharmacy.active()
        );
    }
}