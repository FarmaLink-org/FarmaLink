package com.farmalink.identity.infrastructure.adapter.in.web;

import com.farmalink.identity.domain.port.in.GetAuthProvidersUseCase;
import com.farmalink.identity.domain.port.in.GetAuthProvidersUseCase.AuthProvidersInfo;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/identity/auth")
public class AuthProviderController {

    private final GetAuthProvidersUseCase getAuthProvidersUseCase;

    public AuthProviderController(GetAuthProvidersUseCase getAuthProvidersUseCase) {
        this.getAuthProvidersUseCase = getAuthProvidersUseCase;
    }

    @GetMapping("/providers")
    public ResponseEntity<AuthProvidersInfo> getProviders() {
        return ResponseEntity.ok(getAuthProvidersUseCase.getProviders());
    }
}