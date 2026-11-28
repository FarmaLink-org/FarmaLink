package com.farmalink.identity.domain.port.in;

import java.util.List;

public interface GetAuthProvidersUseCase {
    record AuthProvidersInfo(
            boolean activeDirectoryEnabled,
            String directoryDomain,
            String providerType,
            List<String> roles
    ) {}

    AuthProvidersInfo getProviders();
}