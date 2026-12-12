package com.farmalink.organization.application.service;

import com.farmalink.organization.domain.model.Pharmacy;
import com.farmalink.organization.domain.port.out.PharmacyQueryPort;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GetPharmacyByIdServiceTest {

    @Test
    void shouldReturnPharmacyWhenFound() {
        PharmacyQueryPort queryPort = mock(PharmacyQueryPort.class);
        UUID id = UUID.fromString("11111111-1111-1111-1111-111111111101");
        Pharmacy expected = new Pharmacy(id, "1790011223001", "Farmacias del Sur S.A.", "FarmaSur", true);
        when(queryPort.findById(id)).thenReturn(Optional.of(expected));

        GetPharmacyByIdService service = new GetPharmacyByIdService(queryPort);
        Optional<Pharmacy> result = service.getPharmacyById(id);

        assertTrue(result.isPresent());
        assertEquals(expected, result.get());
        verify(queryPort).findById(id);
    }

    @Test
    void shouldReturnEmptyWhenNotFound() {
        PharmacyQueryPort queryPort = mock(PharmacyQueryPort.class);
        UUID id = UUID.fromString("99999999-9999-9999-9999-999999999999");
        when(queryPort.findById(id)).thenReturn(Optional.empty());

        GetPharmacyByIdService service = new GetPharmacyByIdService(queryPort);
        Optional<Pharmacy> result = service.getPharmacyById(id);

        assertTrue(result.isEmpty());
        verify(queryPort).findById(id);
    }
}