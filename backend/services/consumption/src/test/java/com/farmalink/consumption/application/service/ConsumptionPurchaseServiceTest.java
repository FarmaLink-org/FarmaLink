package com.farmalink.consumption.application.service;

import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseItem;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseCommand;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseItemCommand;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConsumptionPurchaseServiceTest {

    @Test
    void shouldRegisterPendingPurchaseAndCalculateLineTotal() {
        PurchaseRepositoryPort repositoryPort = mock(PurchaseRepositoryPort.class);
        when(repositoryPort.existsById("PUR-01")).thenReturn(false);
        when(repositoryPort.save(any(Purchase.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ConsumptionPurchaseService service = new ConsumptionPurchaseService(repositoryPort);
        RegisterPurchaseCommand command = new RegisterPurchaseCommand(
                "PUR-01",
                "COMP-01",
                "PHARM-01",
                "BR-01",
                "EMP-01",
                new BigDecimal("25.00"),
                Instant.parse("2026-12-12T10:00:00Z"),
                "2026-12",
                "cajero@farmalink.ec",
                List.of(new RegisterPurchaseItemCommand(
                        "MED-01",
                        "Ibuprofeno 400mg",
                        "Analgesicos",
                        2,
                        new BigDecimal("12.50")
                ))
        );

        Purchase created = service.register(command);

        assertEquals("PUR-01", created.getId());
        assertEquals(PurchaseStatus.PENDING, created.getStatus());
        assertEquals(new BigDecimal("25.00"), created.getTotal());
        assertEquals(new BigDecimal("25.00"), created.getItems().get(0).lineTotal());
        verify(repositoryPort).save(any(Purchase.class));
    }

    @Test
    void shouldThrowDuplicatePurchaseExceptionWhenIdExists() {
        PurchaseRepositoryPort repositoryPort = mock(PurchaseRepositoryPort.class);
        when(repositoryPort.existsById("PUR-01")).thenReturn(true);

        ConsumptionPurchaseService service = new ConsumptionPurchaseService(repositoryPort);
        RegisterPurchaseCommand command = new RegisterPurchaseCommand(
                "PUR-01",
                "COMP-01",
                "PHARM-01",
                "BR-01",
                "EMP-01",
                new BigDecimal("10.00"),
                Instant.now(),
                "2026-12",
                null,
                List.of(new RegisterPurchaseItemCommand("MED-01", "Paracetamol", "General", 1, new BigDecimal("10.00")))
        );

        assertThrows(DuplicatePurchaseException.class, () -> service.register(command));
    }

    @Test
    void shouldThrowPurchaseNotFoundExceptionWhenMissing() {
        PurchaseRepositoryPort repositoryPort = mock(PurchaseRepositoryPort.class);
        when(repositoryPort.findById("PUR-404")).thenReturn(Optional.empty());

        ConsumptionPurchaseService service = new ConsumptionPurchaseService(repositoryPort);

        assertThrows(PurchaseNotFoundException.class, () -> service.getById("PUR-404"));
    }

    @Test
    void shouldConfirmAndRejectPurchaseLifecycleTransitions() {
        PurchaseItem item = new PurchaseItem(1L, "MED-01", "Amoxicilina", "Antibioticos", 1, new BigDecimal("15.00"));
        Purchase purchase = new Purchase(
                "PUR-02", "COMP-01", "PHARM-01", "BR-01", "EMP-01",
                new BigDecimal("15.00"), Instant.now(), "2026-12",
                PurchaseStatus.PENDING, null, null, List.of(item)
        );

        purchase.confirm();
        assertEquals(PurchaseStatus.CONFIRMED, purchase.getStatus());
        assertThrows(IllegalStateException.class, () -> purchase.reject("Tarde"));

        Purchase rejectedPurchase = new Purchase(
                "PUR-03", "COMP-01", "PHARM-01", "BR-01", "EMP-01",
                new BigDecimal("15.00"), Instant.now(), "2026-12",
                PurchaseStatus.PENDING, null, null, List.of(item)
        );
        rejectedPurchase.reject("Sin saldo");
        assertEquals(PurchaseStatus.REJECTED, rejectedPurchase.getStatus());
        assertEquals("Sin saldo", rejectedPurchase.getVoidReason());
    }
}