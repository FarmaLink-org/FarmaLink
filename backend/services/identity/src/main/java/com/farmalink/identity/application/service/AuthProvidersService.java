package com.farmalink.identity.application.service;

import com.farmalink.identity.domain.port.in.GetAuthProvidersUseCase;
import com.farmalink.identity.domain.port.out.ActiveDirectoryPort;

public class AuthProvidersService implements GetAuthProvidersUseCase {

    private final ActiveDirectoryPort activeDirectoryPort;

    public AuthProvidersService(ActiveDirectoryPort activeDirectoryPort) {
        this.activeDirectoryPort = activeDirectoryPort;
    }

    @Override
    public AuthProvidersInfo getProviders() {
        return new AuthProvidersInfo(
                activeDirectoryPort.isDirectoryEnabled(),
                activeDirectoryPort.getDirectoryDomain(),
                activeDirectoryPort.getProviderType(),
                activeDirectoryPort.getSupportedRoles()
        );
    }
}