package com.farmalink.identity.infrastructure.config;

import com.farmalink.identity.application.service.AuthProvidersService;
import com.farmalink.identity.application.service.IdentityAuthService;
import com.farmalink.identity.application.service.IdentityHealthService;
import com.farmalink.identity.domain.port.in.AuthenticateUserUseCase;
import com.farmalink.identity.domain.port.in.CheckIdentityHealthUseCase;
import com.farmalink.identity.domain.port.in.GetAuthProvidersUseCase;
import com.farmalink.identity.domain.port.out.AccessTokenPort;
import com.farmalink.identity.domain.port.out.ActiveDirectoryPort;
import com.farmalink.identity.domain.port.out.DirectoryAuthenticationPort;
import com.farmalink.identity.domain.port.out.ServiceInfoPort;
import com.farmalink.identity.infrastructure.adapter.out.persistence.RoleRepository;
import com.farmalink.identity.infrastructure.adapter.out.persistence.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HexagonalWiringConfig {

    @Bean
    public CheckIdentityHealthUseCase checkIdentityHealthUseCase(ServiceInfoPort serviceInfoPort) {
        return new IdentityHealthService(serviceInfoPort);
    }

    @Bean
    public GetAuthProvidersUseCase getAuthProvidersUseCase(ActiveDirectoryPort activeDirectoryPort) {
        return new AuthProvidersService(activeDirectoryPort);
    }

    @Bean
    public AuthenticateUserUseCase authenticateUserUseCase(
            ActiveDirectoryPort activeDirectoryPort,
            DirectoryAuthenticationPort directoryAuthenticationPort,
            UserRepository userRepository,
            RoleRepository roleRepository,
            AccessTokenPort accessTokenPort
    ) {
        return new IdentityAuthService(
                activeDirectoryPort,
                directoryAuthenticationPort,
                userRepository,
                roleRepository,
                accessTokenPort
        );
    }
}