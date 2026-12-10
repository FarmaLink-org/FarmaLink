package com.farmalink.identity.infrastructure.adapter.out.directory;

import com.farmalink.identity.domain.port.out.ActiveDirectoryPort;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ActiveDirectoryConfigAdapter implements ActiveDirectoryPort {

    private final boolean enabled;
    private final String domain;
    private final String providerType;

    public ActiveDirectoryConfigAdapter(
            @Value("${app.auth.active-directory.enabled}") boolean enabled,
            @Value("${app.auth.active-directory.domain}") String domain,
            @Value("${app.auth.active-directory.provider-type}") String providerType
    ) {
        this.enabled = enabled;
        this.domain = domain;
        this.providerType = providerType;
    }

    @Override
    public boolean isDirectoryEnabled() {
        return enabled;
    }

    @Override
    public String getDirectoryDomain() {
        return domain;
    }

    @Override
    public String getProviderType() {
        return providerType;
    }

    @Override
    public List<String> getSupportedRoles() {
        return List.of("PHARMACY", "COMPANY", "ADMIN");
    }
}