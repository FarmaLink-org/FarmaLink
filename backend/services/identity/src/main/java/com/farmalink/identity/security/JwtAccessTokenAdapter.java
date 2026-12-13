package com.farmalink.identity.security;

import com.farmalink.identity.domain.port.out.AccessTokenPort;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class JwtAccessTokenAdapter implements AccessTokenPort {

    private final JwtTokenService jwtTokenService;

    public JwtAccessTokenAdapter(JwtTokenService jwtTokenService) {
        this.jwtTokenService = jwtTokenService;
    }

    @Override
    public IssuedAccessToken issue(String subject, List<String> roles, String organizationId) {
        JwtTokenService.IssuedToken issued = jwtTokenService.issueToken(subject, roles, organizationId);
        return new IssuedAccessToken(issued.accessToken(), issued.expiresAt());
    }
}
