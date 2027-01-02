package com.farmalink.catalog.infrastructure.adapter.in.web;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * PHARMACY solo accede a los productos de su farmacia (claim "organizationId" del JWT),
 * aunque cambie los parámetros. ADMIN puede consultar cualquier farmacia.
 */
final class CallerScope {

    private CallerScope() {
    }

    /** Devuelve la farmacia a la que se limita la consulta, o null si no hay restricción. */
    static String pharmacyFilter(Authentication authentication, String requested) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication is required");
        }
        String clean = requested == null || requested.isBlank() ? null : requested.trim();
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (admin) {
            return clean;
        }
        String organizationId = authentication instanceof JwtAuthenticationToken token
                ? token.getToken().getClaimAsString("organizationId")
                : null;
        if (organizationId == null || organizationId.isBlank()) {
            throw new AccessDeniedException("The token has no organizationId");
        }
        if (clean != null && !clean.equals(organizationId)) {
            throw new AccessDeniedException("You can only access data of your own pharmacy");
        }
        return organizationId;
    }
}
