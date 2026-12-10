
package com.farmalink.identity.infrastructure.adapter.in.web;

import com.farmalink.identity.domain.model.AuthenticatedUser;
import com.farmalink.identity.domain.port.in.AuthenticateUserUseCase;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/identity/auth")
public class AuthController {

    public record LoginRequest(
            String identifier,
            String password,
            boolean useActiveDirectory,
            String requestedRole
    ) {}

    private final AuthenticateUserUseCase authenticateUserUseCase;

    public AuthController(AuthenticateUserUseCase authenticateUserUseCase) {
        this.authenticateUserUseCase = authenticateUserUseCase;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {

        try {
            AuthenticatedUser user = authenticateUserUseCase.login(
                    request.identifier(),
                    request.password(),
                    request.useActiveDirectory(),
                    request.requestedRole()
            );

            return ResponseEntity.ok(user);

        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", ex.getMessage()));

        } catch (SecurityException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(
            @RequestHeader(value = "Authorization", required = false)
            String authorization
    ) {

        return authenticateUserUseCase.validateToken(authorization)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of(
                                "error",
                                "Session is invalid or has expired"
                        )));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @RequestHeader(value = "Authorization", required = false)
            String authorization
    ) {

        authenticateUserUseCase.logout(authorization);

        return ResponseEntity.ok(
                Map.of("status", "LOGGED_OUT")
        );
    }
}
