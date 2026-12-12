package com.farmalink.identity.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WellKnownAndTokenController {

    private final RsaKeyProvider rsaKeyProvider;
    private final JwtTokenService jwtTokenService;
    private final String issuer;

    public WellKnownAndTokenController(
            RsaKeyProvider rsaKeyProvider,
            JwtTokenService jwtTokenService,
            @Value("${app.jwt.issuer:http://localhost:8081}") String issuer
    ) {
        this.rsaKeyProvider = rsaKeyProvider;
        this.jwtTokenService = jwtTokenService;
        this.issuer = issuer;
    }

    @GetMapping(value = "/.well-known/jwks.json", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> jwks() {
        return rsaKeyProvider.getPublicJwkSet().toJSONObject();
    }

    @GetMapping(value = "/.well-known/openid-configuration", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> openIdConfiguration() {
        return Map.of(
                "issuer", issuer,
                "jwks_uri", issuer + "/.well-known/jwks.json",
                "token_endpoint", issuer + "/api/v1/auth/token",
                "id_token_signing_alg_values_supported", List.of("RS256"),
                "subject_types_supported", List.of("public")
        );
    }

    @PostMapping("/api/v1/auth/token")
    public ResponseEntity<JwtTokenService.IssuedToken> issueToken(@RequestBody TokenRequest request) {
        List<String> roles = request.roles() == null || request.roles().isEmpty()
                ? List.of("USER")
                : request.roles();
        return ResponseEntity.ok(jwtTokenService.issueToken(
                request.sub(),
                roles,
                request.organizationId()
        ));
    }

    public record TokenRequest(
            @NotBlank String sub,
            @NotEmpty List<String> roles,
            @NotBlank String organizationId
    ) {
    }
}