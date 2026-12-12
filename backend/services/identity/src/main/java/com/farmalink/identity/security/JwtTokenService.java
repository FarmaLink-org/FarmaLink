package com.farmalink.identity.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final RsaKeyProvider rsaKeyProvider;
    private final String issuer;
    private final long ttlMinutes;

    public JwtTokenService(
            RsaKeyProvider rsaKeyProvider,
            @Value("${app.jwt.issuer:http://localhost:8081}") String issuer,
            @Value("${app.jwt.ttl-minutes:15}") long ttlMinutes
    ) {
        this.rsaKeyProvider = rsaKeyProvider;
        this.issuer = issuer;
        this.ttlMinutes = ttlMinutes;
    }

    public IssuedToken issueToken(String subject, List<String> roles, String organizationId) {
        try {
            Instant now = Instant.now();
            Instant expiresAt = now.plusSeconds(ttlMinutes * 60);

            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(subject)
                    .issuer(issuer)
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(expiresAt))
                    .claim("roles", roles)
                    .claim("organizationId", organizationId)
                    .build();

            JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.RS256)
                    .keyID(rsaKeyProvider.getRsaJwk().getKeyID())
                    .build();

            SignedJWT signedJWT = new SignedJWT(header, claims);
            JWSSigner signer = new RSASSASigner(rsaKeyProvider.getRsaJwk().toPrivateKey());
            signedJWT.sign(signer);

            return new IssuedToken(signedJWT.serialize(), "Bearer", ttlMinutes * 60, expiresAt);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to sign JWT", ex);
        }
    }

    public record IssuedToken(
            String accessToken,
            String tokenType,
            long expiresInSeconds,
            Instant expiresAt
    ) {
    }
}