package com.farmalink.identity.infrastructure.adapter.in.web;

import com.farmalink.identity.application.service.IdentityAuthService;
import com.farmalink.identity.domain.model.AuthenticatedUser;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/identity/auth")
public class RegistrationController {
    public record RegistrationRequest(String fullName, String email, String password, String role, String organizationName) {}
    private final IdentityAuthService identityAuthService;
    public RegistrationController(IdentityAuthService identityAuthService) { this.identityAuthService = identityAuthService; }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegistrationRequest request) {
        try {
            AuthenticatedUser user = identityAuthService.register(request.fullName(), request.email(), request.password(), request.role(), request.organizationName());
            return ResponseEntity.status(HttpStatus.CREATED).body(user);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }
}
