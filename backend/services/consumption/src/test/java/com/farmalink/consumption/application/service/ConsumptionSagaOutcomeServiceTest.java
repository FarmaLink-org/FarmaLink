package com.farmalink.consumption.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.consumption.domain.model.OutboxEvent;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseItem;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import com.farmalink.consumption.domain.port.in.QuotaRejectedEvent;
import com.farmalink.consumption.domain.port.in.QuotaReservedEvent;
import com.farmalink.consumption.domain.port.out.OutboxEventRepositoryPort;
import com.farmalink.consumption.domain.port.out.ProcessedMessageRepositoryPort;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConsumptionSagaOutcomeServiceTest {

    private Purchase samplePendingPurchase() {
        return new Purchase(
                "PUR-20",
                "COMP-01",
                "PHARM-01",
                "BR-01",
                "EMP-01",
                new BigDecimal("25.00"),
                Instant.parse("2026-12-12T22:00:00Z"),
                "2026-12",
                PurchaseStatus.PENDING,
                "user@farmalink.ec",
                null,
                List.of(new PurchaseItem(1L, "MED-01", "Ibuprofeno", "Analgesicos", 5, new BigDecimal("5.00")))
        );
    }

    @Test
    void shouldConfirmPurchaseAndEnqueueConsumptionConfirmedOnQuotaReserved() {
        PurchaseRepositoryPort purchaseRepo = mock(PurchaseRepositoryPort.class);
        ProcessedMessageRepositoryPort msgRepo = mock(ProcessedMessageRepositoryPort.class);
        OutboxEventRepositoryPort outboxRepo = mock(OutboxEventRepositoryPort.class);
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

        Purchase pending = samplePendingPurchase();
        when(msgRepo.existsByMessageId("MSG-RES-1")).thenReturn(false);
        when(purchaseRepo.findById("PUR-20")).thenReturn(Optional.of(pending));
        when(purchaseRepo.save(any(Purchase.class))).thenAnswer(inv -> inv.getArgument(0));
        when(outboxRepo.save(any(OutboxEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        ConsumptionSagaOutcomeService service = new ConsumptionSagaOutcomeService(
                purchaseRepo, msgRepo, outboxRepo, mapper
        );
        service.onQuotaReserved(new QuotaReservedEvent(
                "MSG-RES-1",
                Instant.parse("2026-12-12T22:01:00Z"),
                "PUR-20",
                "EMP-01",
                new BigDecimal("25.00")
        ));

        assertEquals(PurchaseStatus.CONFIRMED, pending.getStatus());
        ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(outboxCaptor.capture());
        assertEquals("consumption.confirmed", outboxCaptor.getValue().getType());
        assertEquals("PUR-20", outboxCaptor.getValue().getAggregateId());
    }

    @Test
    void shouldRejectPurchaseOnQuotaRejected() {
        PurchaseRepositoryPort purchaseRepo = mock(PurchaseRepositoryPort.class);
        ProcessedMessageRepositoryPort msgRepo = mock(ProcessedMessageRepositoryPort.class);
        OutboxEventRepositoryPort outboxRepo = mock(OutboxEventRepositoryPort.class);
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

        Purchase pending = samplePendingPurchase();
        when(msgRepo.existsByMessageId("MSG-REJ-1")).thenReturn(false);
        when(purchaseRepo.findById("PUR-20")).thenReturn(Optional.of(pending));
        when(purchaseRepo.save(any(Purchase.class))).thenAnswer(inv -> inv.getArgument(0));

        ConsumptionSagaOutcomeService service = new ConsumptionSagaOutcomeService(
                purchaseRepo, msgRepo, outboxRepo, mapper
        );
        service.onQuotaRejected(new QuotaRejectedEvent(
                "MSG-REJ-1",
                Instant.parse("2026-12-12T22:02:00Z"),
                "PUR-20",
                "EMP-01",
                new BigDecimal("25.00"),
                "INSUFFICIENT_QUOTA"
        ));

        assertEquals(PurchaseStatus.REJECTED, pending.getStatus());
        assertEquals("INSUFFICIENT_QUOTA", pending.getVoidReason());
        verify(outboxRepo, never()).save(any());
    }

    @Test
    void shouldIgnoreDuplicateQuotaMessage() {
        PurchaseRepositoryPort purchaseRepo = mock(PurchaseRepositoryPort.class);
        ProcessedMessageRepositoryPort msgRepo = mock(ProcessedMessageRepositoryPort.class);
        OutboxEventRepositoryPort outboxRepo = mock(OutboxEventRepositoryPort.class);
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

        when(msgRepo.existsByMessageId("MSG-DUP-1")).thenReturn(true);

        ConsumptionSagaOutcomeService service = new ConsumptionSagaOutcomeService(
                purchaseRepo, msgRepo, outboxRepo, mapper
        );
        service.onQuotaReserved(new QuotaReservedEvent(
                "MSG-DUP-1", Instant.now(), "PUR-20", "EMP-01", new BigDecimal("25.00")
        ));

        verify(purchaseRepo, never()).findById(any());
        verify(outboxRepo, never()).save(any());
    }
}