package com.farmalink.identity.domain.port.out;

import java.time.Instant;
import java.util.List;

/**
 * Emite el token de acceso que el cliente enviará a los demás servicios.
 * La implementación real firma un JWT con RSA (ver JwtAccessTokenAdapter).
 */
public interface AccessTokenPort {

    IssuedAccessToken issue(String subject, List<String> roles, String organizationId);

    record IssuedAccessToken(String value, Instant expiresAt) {
    }
}
