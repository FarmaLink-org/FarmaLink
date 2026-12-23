package com.farmalink.consumption.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.consumption.domain.model.OutboxEvent;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseCommand;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseItemCommand;
import com.farmalink.consumption.domain.port.out.OutboxEventPublisherPort;
import com.farmalink.consumption.domain.port.out.OutboxEventRepositoryPort;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import com.farmalink.consumption.infrastructure.adapter.out.messaging.OutboxMessageRelayer;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxRelayerAndServiceTest {

    @Test
    void shouldPersistPendingPurchaseAndOutboxEventWithRequiredPayloadFields() throws Exception {
        PurchaseRepositoryPort purchaseRepo = mock(PurchaseRepositoryPort.class);
        OutboxEventRepositoryPort outboxRepo = mock(OutboxEventRepositoryPort.class);
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

        when(purchaseRepo.existsById("PUR-OUT-1")).thenReturn(false);
        when(purchaseRepo.save(any(Purchase.class))).thenAnswer(inv -> inv.getArgument(0));
        when(outboxRepo.save(any(OutboxEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        ConsumptionPurchaseService service = new ConsumptionPurchaseService(purchaseRepo, outboxRepo, mapper);
        RegisterPurchaseCommand cmd = new RegisterPurchaseCommand(
                "PUR-OUT-1",
                "COMP-01",
                "PHARM-01",
                "BR-01",
                "EMP-01",
                new BigDecimal("30.00"),
                Instant.parse("2026-12-12T20:00:00Z"),
                "2026-12",
                "cajero@farmalink.ec",
                List.of(new RegisterPurchaseItemCommand("MED-01", "Omeprazol", "Gastro", 3, new BigDecimal("10.00")))
        );

        Purchase saved = service.register(cmd);
        assertEquals(PurchaseStatus.PENDING, saved.getStatus());

        ArgumentCaptor<OutboxEvent> eventCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(eventCaptor.capture());

        OutboxEvent event = eventCaptor.getValue();
        assertEquals("PUR-OUT-1", event.getAggregateId());
        assertEquals("consumption.registered", event.getType());
        assertNotNull(event.getCreatedAt());
        assertTrue(event.getProcessedAt() == null);

        JsonNode payloadJson = mapper.readTree(event.getPayload());
        assertDoesNotThrowUuid(payloadJson.get("messageId").asText());
        assertEquals("2026-12-12T20:00:00Z", payloadJson.get("occurredAt").asText());
        assertEquals("PUR-OUT-1", payloadJson.get("purchaseId").asText());
        assertEquals("EMP-01", payloadJson.get("employeeId").asText());
        assertEquals(0, new BigDecimal("30.00").compareTo(payloadJson.get("amount").decimalValue()));
    }

    @Test
    void shouldRelayPendingEventsAndMarkProcessedAt() {
        OutboxEventRepositoryPort outboxRepo = mock(OutboxEventRepositoryPort.class);
        OutboxEventPublisherPort publisher = mock(OutboxEventPublisherPort.class);

        OutboxEvent pending = OutboxEvent.pending(
                "PUR-OUT-2",
                "consumption.registered",
                "{\"purchaseId\":\"PUR-OUT-2\"}",
                Instant.parse("2026-12-12T20:05:00Z")
        );
        when(outboxRepo.findPendingOrderedByCreatedAt()).thenReturn(List.of(pending));
        when(outboxRepo.save(any(OutboxEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        OutboxMessageRelayer relayer = new OutboxMessageRelayer(outboxRepo, publisher);
        relayer.relayPendingEvents();

        verify(publisher).publish(pending);
        assertTrue(pending.isProcessed());
        assertNotNull(pending.getProcessedAt());
        verify(outboxRepo).save(pending);
    }

    private static void assertDoesNotThrowUuid(String value) {
        UUID.fromString(value);
    }
}