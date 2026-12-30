package com.farmalink.consumption.application.service;

import com.farmalink.consumption.domain.port.in.RegisterPurchaseCommand;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseItemCommand;
import com.farmalink.consumption.domain.port.out.OutboxEventRepositoryPort;
import com.farmalink.consumption.domain.port.out.PharmacyVerificationPort;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import com.farmalink.consumption.infrastructure.adapter.in.web.ConsumptionExceptionHandler;
import com.farmalink.consumption.infrastructure.adapter.in.web.ErrorResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ConsumptionPurchaseCircuitBreakerTest {

    @Test
    void shouldNotCreatePurchaseAndShouldReturn503WhenOrganizationFails() {
        PurchaseRepositoryPort purchaseRepo = mock(PurchaseRepositoryPort.class);
        OutboxEventRepositoryPort outboxRepo = mock(OutboxEventRepositoryPort.class);
        PharmacyVerificationPort pharmacyPort = mock(PharmacyVerificationPort.class);

        doThrow(new OrganizationUnavailableException("Organization service unavailable"))
                .when(pharmacyPort)
                .verifyPharmacyExists("PHARM-01");

        ConsumptionPurchaseService service = new ConsumptionPurchaseService(
                purchaseRepo, outboxRepo, pharmacyPort, null
        );

        RegisterPurchaseCommand command = new RegisterPurchaseCommand(
                "PUR-99",
                "COMP-01",
                "PHARM-01",
                "BR-01",
                "EMP-01",
                new BigDecimal("15.00"),
                Instant.parse("2026-12-12T23:50:00Z"),
                "2026-12",
                "user@farmalink.ec",
                List.of(new RegisterPurchaseItemCommand(
                        "MED-01", "Paracetamol", "Analgesicos", 3, new BigDecimal("5.00")
                ))
        );

        OrganizationUnavailableException ex = assertThrows(
                OrganizationUnavailableException.class,
                () -> service.register(command)
        );
        verify(purchaseRepo, never()).save(any());
        verify(outboxRepo, never()).save(any());

        ConsumptionExceptionHandler handler = new ConsumptionExceptionHandler();
        ResponseEntity<ErrorResponse> response = handler.handleOrganizationUnavailable(ex);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals("ORGANIZATION_UNAVAILABLE", response.getBody().code());
    }
}