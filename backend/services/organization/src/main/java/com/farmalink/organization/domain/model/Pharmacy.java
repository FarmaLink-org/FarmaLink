package com.farmalink.organization.domain.model;

import java.util.UUID;

public record Pharmacy(
        UUID id,
        String taxId,
        String legalName,
        String tradeName,
        boolean active
) {
}