package com.farmalink.consumption.infrastructure.adapter.in.web;

import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Quién llama y a qué organización pertenece (claim "organizationId" del JWT de Identity).
 * COMPANY solo ve compras de su empresa y PHARMACY solo las de su farmacia, aunque cambien los parámetros.
 */
final class CallerScope {

    private final boolean admin;
    private final boolean company;
    private final boolean pharmacy;
    private final String organizationId;

    private CallerScope(boolean admin, boolean company, boolean pharmacy, String organizationId) {
        this.admin = admin;
        this.company = company;
        this.pharmacy = pharmacy;
        this.organizationId = organizationId;
    }

    static CallerScope from(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication is required");
        }
        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        String organizationId = authentication instanceof JwtAuthenticationToken jwtAuthentication
                ? jwtAuthentication.getToken().getClaimAsString("organizationId")
                : null;
        return new CallerScope(
                roles.contains("ROLE_ADMIN"),
                roles.contains("ROLE_COMPANY"),
                roles.contains("ROLE_PHARMACY"),
                organizationId
        );
    }

    String companyFilter(String requested) {
        return scoped(company, requested);
    }

    String pharmacyFilter(String requested) {
        return scoped(pharmacy, requested);
    }

    private String scoped(boolean restrictedRole, String requested) {
        String clean = requested == null || requested.isBlank() ? null : requested.trim();
        if (restrictedRole && !admin) {
            if (organizationId == null || organizationId.isBlank()) {
                throw new AccessDeniedException("The token has no organizationId");
            }
            if (clean != null && !clean.equals(organizationId)) {
                throw new AccessDeniedException("You can only access data of your own organization");
            }
            return organizationId;
        }
        return clean;
    }
}
