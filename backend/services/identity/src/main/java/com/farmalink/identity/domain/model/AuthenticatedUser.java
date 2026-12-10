package com.farmalink.identity.domain.model;

import java.time.Instant;

public record AuthenticatedUser(
        String token,
        String username,
        String fullName,
        String role,
        String tenantId,
        String authSource,
        Instant expiresAt
) {
}