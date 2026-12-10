
package com.farmalink.organization.application.service;

import com.farmalink.organization.domain.port.out.ServiceInfoPort;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrganizationHealthServiceTest {

    @Test
    void shouldReturnHealthyServiceStatus() {
        ServiceInfoPort port = mock(ServiceInfoPort.class);

        when(port.getServiceName()).thenReturn("organization");
        when(port.getVersion()).thenReturn("0.1.0");
        when(port.getEnvironment()).thenReturn("test");

        OrganizationHealthService service = new OrganizationHealthService(port);

        var result = service.checkHealth();

        assertEquals("organization", result.serviceName());
        assertEquals("0.1.0", result.version());
        assertEquals("test", result.environment());
        assertEquals("UP", result.status());
        assertNotNull(result.checkedAt());
    }
}
