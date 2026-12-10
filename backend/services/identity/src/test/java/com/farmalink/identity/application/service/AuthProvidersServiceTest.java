
package com.farmalink.identity.application.service;

import com.farmalink.identity.domain.port.out.ActiveDirectoryPort;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthProvidersServiceTest {

    @Test
    void shouldReturnConfiguredAuthenticationProviders() {
        ActiveDirectoryPort port = mock(ActiveDirectoryPort.class);

        when(port.isDirectoryEnabled()).thenReturn(true);
        when(port.getDirectoryDomain()).thenReturn("example.com");
        when(port.getProviderType()).thenReturn("ACTIVE_DIRECTORY");
        when(port.getSupportedRoles()).thenReturn(
                List.of("COMPANY", "PHARMACY", "ADMIN")
        );

        AuthProvidersService service = new AuthProvidersService(port);

        var result = service.getProviders();

        assertTrue(result.activeDirectoryEnabled());
        assertEquals("example.com", result.directoryDomain());
        assertEquals("ACTIVE_DIRECTORY", result.providerType());
        assertEquals(
                List.of("COMPANY", "PHARMACY", "ADMIN"),
                result.roles()
        );
    }
}
