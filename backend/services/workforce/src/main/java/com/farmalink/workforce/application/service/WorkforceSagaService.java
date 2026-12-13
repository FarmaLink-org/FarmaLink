package com.farmalink.workforce.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import com.farmalink.workforce.domain.model.OutboxEvent;
import com.farmalink.workforce.domain.model.ProcessedMessage;
import com.farmalink.workforce.domain.port.in.ConsumptionRegisteredEvent;
import com.farmalink.workforce.domain.port.in.ProcessConsumptionSagaUseCase;
import com.farmalink.workforce.domain.port.out.EmployeeRepositoryPort;
import com.farmalink.workforce.domain.port.out.OutboxEventRepositoryPort;
import com.farmalink.workforce.domain.port.out.ProcessedMessageRepositoryPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

public class WorkforceSagaService implements ProcessConsumptionSagaUseCase {

    public static final String EVENT_CONSUMPTION_REGISTERED = "consumption.registered";
    public static final String EVENT_QUOTA_RESERVED = "quota.reserved";
    public static final String EVENT_QUOTA_REJECTED = "quota.rejected";

    private static final Logger log = LoggerFactory.getLogger(WorkforceSagaService.class);

    private final EmployeeRepositoryPort employeeRepositoryPort;
    private final ProcessedMessageRepositoryPort processedMessageRepositoryPort;
    private final OutboxEventRepositoryPort outboxEventRepositoryPort;
    private final ObjectMapper objectMapper;

    public WorkforceSagaService(
            EmployeeRepositoryPort employeeRepositoryPort,
            ProcessedMessageRepositoryPort processedMessageRepositoryPort,
            OutboxEventRepositoryPort outboxEventRepositoryPort,
            ObjectMapper objectMapper
    ) {
        this.employeeRepositoryPort = Objects.requireNonNull(
                employeeRepositoryPort,
                "employeeRepositoryPort is required"
        );
        this.processedMessageRepositoryPort = Objects.requireNonNull(
                processedMessageRepositoryPort,
                "processedMessageRepositoryPort is required"
        );
        this.outboxEventRepositoryPort = Objects.requireNonNull(
                outboxEventRepositoryPort,
                "outboxEventRepositoryPort is required"
        );
        this.objectMapper = Objects.requireNonNullElseGet(
                objectMapper,
                () -> new ObjectMapper().findAndRegisterModules()
        );
    }

    @Override
    @Transactional
    public void handle(ConsumptionRegisteredEvent event) {
        Objects.requireNonNull(event, "event is required");
        if (event.messageId() == null || event.messageId().isBlank()) {
            throw new IllegalArgumentException("messageId is required");
        }
        String messageId = event.messageId().trim();

        if (processedMessageRepositoryPort.existsByMessageId(messageId)) {
            log.info("Duplicate consumption.registered messageId={} ignored", messageId);
            return;
        }

        Instant now = Instant.now();
        LocalDate evaluatedOn = event.occurredAt() != null
                ? event.occurredAt().atZone(ZoneOffset.UTC).toLocalDate()
                : LocalDate.now(ZoneOffset.UTC);

        Optional<Employee> employeeOpt = employeeRepositoryPort.findById(event.employeeId());
        BigDecimal amount = event.amount() != null ? event.amount() : BigDecimal.ZERO;

        if (employeeOpt.isEmpty()) {
            String payload = buildRejectedPayload(
                    UUID.randomUUID().toString(),
                    now,
                    event.purchaseId(),
                    event.employeeId(),
                    amount,
                    "EMPLOYEE_NOT_FOUND"
            );
            outboxEventRepositoryPort.save(
                    OutboxEvent.pending(event.purchaseId(), EVENT_QUOTA_REJECTED, payload, now)
            );
        } else {
            Employee employee = employeeOpt.get();
            if (employee.getStatus() != EmployeeStatus.ACTIVE) {
                String payload = buildRejectedPayload(
                        UUID.randomUUID().toString(),
                        now,
                        event.purchaseId(),
                        event.employeeId(),
                        amount,
                        "EMPLOYEE_NOT_ACTIVE"
                );
                outboxEventRepositoryPort.save(
                        OutboxEvent.pending(event.purchaseId(), EVENT_QUOTA_REJECTED, payload, now)
                );
            } else if (!employee.canReserve(amount, evaluatedOn)) {
                String payload = buildRejectedPayload(
                        UUID.randomUUID().toString(),
                        now,
                        event.purchaseId(),
                        event.employeeId(),
                        amount,
                        "INSUFFICIENT_QUOTA"
                );
                outboxEventRepositoryPort.save(
                        OutboxEvent.pending(event.purchaseId(), EVENT_QUOTA_REJECTED, payload, now)
                );
            } else {
                employee.reserveQuota(amount, evaluatedOn);
                employeeRepositoryPort.save(employee);
                String payload = buildReservedPayload(
                        UUID.randomUUID().toString(),
                        now,
                        event.purchaseId(),
                        event.employeeId(),
                        amount,
                        employee.getReservedQuota()
                );
                outboxEventRepositoryPort.save(
                        OutboxEvent.pending(event.purchaseId(), EVENT_QUOTA_RESERVED, payload, now)
                );
            }
        }

        processedMessageRepositoryPort.save(
                new ProcessedMessage(messageId, EVENT_CONSUMPTION_REGISTERED, now)
        );
    }

    private String buildReservedPayload(
            String outboxMessageId,
            Instant occurredAt,
            String purchaseId,
            String employeeId,
            BigDecimal amount,
            BigDecimal reservedQuota
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messageId", outboxMessageId);
        body.put("occurredAt", occurredAt.toString());
        body.put("purchaseId", purchaseId);
        body.put("employeeId", employeeId);
        body.put("amount", amount);
        body.put("reservedQuota", reservedQuota);
        return writeJson(body);
    }

    private String buildRejectedPayload(
            String outboxMessageId,
            Instant occurredAt,
            String purchaseId,
            String employeeId,
            BigDecimal amount,
            String reason
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messageId", outboxMessageId);
        body.put("occurredAt", occurredAt.toString());
        body.put("purchaseId", purchaseId);
        body.put("employeeId", employeeId);
        body.put("amount", amount);
        body.put("reason", reason);
        return writeJson(body);
    }

    private String writeJson(Map<String, Object> body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize SAGA outbox event payload", ex);
        }
    }
}