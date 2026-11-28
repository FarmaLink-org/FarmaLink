package com.farmalink.identity.domain.port.in;

import com.farmalink.identity.domain.model.AuthenticatedUser;
import java.util.Optional;

public interface AuthenticateUserUseCase {
    AuthenticatedUser login(String identifier, String password, boolean useActiveDirectory, String requestedRole);
    Optional<AuthenticatedUser> validateToken(String token);
    void logout(String token);
}