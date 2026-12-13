package com.farmalink.workforce.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import com.farmalink.workforce.domain.model.OutboxEvent;
import com.farmalink.workforce.domain.port.in.ConsumptionRegisteredEvent;
import com.farmalink.workforce.domain.port.out.EmployeeRepositoryPort;
import com.farmalink.workforce.domain.port.out.OutboxEventRepositoryPort;
import com.farmalink.workforce.domain.port.out.ProcessedMessageRepositoryPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkforceSagaServiceTest {

    @Test
    void shouldReserveQuotaAndPublishQuotaReservedOutboxEvent() throws Exception {
        EmployeeRepositoryPort empRepo = mock(EmployeeRepositoryPort.class);
        ProcessedMessageRepositoryPort msgRepo = mock(ProcessedMessageRepositoryPort.class);
        OutboxEventRepositoryPort outboxRepo = mock(OutboxEventRepositoryPort.class);
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

        Employee activeEmp = new Employee(
                "EMP-01",
                "COMP-01",
                "Ana Perez",
                "Farmacia",
                "Quimica",
                new BigDecimal("100.00"),
                BigDecimal.ZERO,
                EmployeeStatus.ACTIVE,
                null
        );

        when(msgRepo.existsByMessageId("MSG-1")).thenReturn(false);
        when(empRepo.findById("EMP-01")).thenReturn(Optional.of(activeEmp));
        when(empRepo.save(any(Employee.class))).thenAnswer(inv -> inv.getArgument(0));
        when(outboxRepo.save(any(OutboxEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        WorkforceSagaService service = new WorkforceSagaService(empRepo, msgRepo, outboxRepo, mapper);
        service.handle(new ConsumptionRegisteredEvent(
                "MSG-1",
                Instant.parse("2026-12-12T21:00:00Z"),
                "PUR-10",
                "EMP-01",
                new BigDecimal("25.00")
        ));

        assertEquals(0, new BigDecimal("25.00").compareTo(activeEmp.getReservedQuota()));
        assertEquals(0, new BigDecimal("75.00").compareTo(activeEmp.calculateQuota(LocalDate.parse("2026-12-12")).availableQuota()));

        ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(outboxCaptor.capture());
        assertEquals("quota.reserved", outboxCaptor.getValue().getType());
        assertEquals("PUR-10", outboxCaptor.getValue().getAggregateId());

        JsonNode payload = mapper.readTree(outboxCaptor.getValue().getPayload());
        assertEquals("PUR-10", payload.get("purchaseId").asText());
        assertEquals("EMP-01", payload.get("employeeId").asText());
        assertEquals(0, new BigDecimal("25.00").compareTo(payload.get("amount").decimalValue()));
    }

    @Test
    void shouldPublishQuotaRejectedWhenInsufficientQuota() throws Exception {
        EmployeeRepositoryPort empRepo = mock(EmployeeRepositoryPort.class);
        ProcessedMessageRepositoryPort msgRepo = mock(ProcessedMessageRepositoryPort.class);
        OutboxEventRepositoryPort outboxRepo = mock(OutboxEventRepositoryPort.class);
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

        Employee emp = new Employee(
                "EMP-02",
                "COMP-01",
                "Luis Mora",
                "Logistica",
                "Auxiliar",
                new BigDecimal("20.00"),
                BigDecimal.ZERO,
                EmployeeStatus.ACTIVE,
                null
        );

        when(msgRepo.existsByMessageId("MSG-2")).thenReturn(false);
        when(empRepo.findById("EMP-02")).thenReturn(Optional.of(emp));
        when(outboxRepo.save(any(OutboxEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        WorkforceSagaService service = new WorkforceSagaService(empRepo, msgRepo, outboxRepo, mapper);
        service.handle(new ConsumptionRegisteredEvent(
                "MSG-2",
                Instant.parse("2026-12-12T21:05:00Z"),
                "PUR-11",
                "EMP-02",
                new BigDecimal("50.00")
        ));

        assertEquals(0, BigDecimal.ZERO.compareTo(emp.getReservedQuota()));
        verify(empRepo, never()).save(any());

        ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(outboxCaptor.capture());
        assertEquals("quota.rejected", outboxCaptor.getValue().getType());

        JsonNode payload = mapper.readTree(outboxCaptor.getValue().getPayload());
        assertEquals("INSUFFICIENT_QUOTA", payload.get("reason").asText());
    }

    @Test
    void shouldIgnoreDuplicateMessageId() {
        EmployeeRepositoryPort empRepo = mock(EmployeeRepositoryPort.class);
        ProcessedMessageRepositoryPort msgRepo = mock(ProcessedMessageRepositoryPort.class);
        OutboxEventRepositoryPort outboxRepo = mock(OutboxEventRepositoryPort.class);
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

        when(msgRepo.existsByMessageId("MSG-DUP")).thenReturn(true);

        WorkforceSagaService service = new WorkforceSagaService(empRepo, msgRepo, outboxRepo, mapper);
        service.handle(new ConsumptionRegisteredEvent(
                "MSG-DUP",
                Instant.now(),
                "PUR-99",
                "EMP-01",
                new BigDecimal("10.00")
        ));

        verify(empRepo, never()).findById(any());
        verify(outboxRepo, never()).save(any());
        verify(msgRepo, never()).save(any());
    }
}