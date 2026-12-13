package com.farmalink.consumption.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.consumption.domain.model.OutboxEvent;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseItem;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import com.farmalink.consumption.domain.port.in.GetPurchaseUseCase;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseCommand;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseUseCase;
import com.farmalink.consumption.domain.port.out.OutboxEventRepositoryPort;
import com.farmalink.consumption.domain.port.out.PharmacyVerificationPort;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class ConsumptionPurchaseService implements RegisterPurchaseUseCase, GetPurchaseUseCase {

    public static final String EVENT_CONSUMPTION_REGISTERED = "consumption.registered";

    private final PurchaseRepositoryPort purchaseRepositoryPort;
    private final OutboxEventRepositoryPort outboxEventRepositoryPort;
    private final PharmacyVerificationPort pharmacyVerificationPort;
    private final ObjectMapper objectMapper;

    public ConsumptionPurchaseService(PurchaseRepositoryPort purchaseRepositoryPort) {
        this(purchaseRepositoryPort, null, null, new ObjectMapper().findAndRegisterModules());
    }

    public ConsumptionPurchaseService(
            PurchaseRepositoryPort purchaseRepositoryPort,
            OutboxEventRepositoryPort outboxEventRepositoryPort,
            ObjectMapper objectMapper
    ) {
        this(purchaseRepositoryPort, outboxEventRepositoryPort, null, objectMapper);
    }

    public ConsumptionPurchaseService(
            PurchaseRepositoryPort purchaseRepositoryPort,
            OutboxEventRepositoryPort outboxEventRepositoryPort,
            PharmacyVerificationPort pharmacyVerificationPort,
            ObjectMapper objectMapper
    ) {
        this.purchaseRepositoryPort = Objects.requireNonNull(
                purchaseRepositoryPort,
                "purchaseRepositoryPort is required"
        );
        this.outboxEventRepositoryPort = outboxEventRepositoryPort;
        this.pharmacyVerificationPort = pharmacyVerificationPort;
        this.objectMapper = Objects.requireNonNullElseGet(
                objectMapper,
                () -> new ObjectMapper().findAndRegisterModules()
        );
    }

    @Override
    @Transactional
    public Purchase register(RegisterPurchaseCommand command) {
        Objects.requireNonNull(command, "command is required");
        String normalizedId = command.id() != null ? command.id().trim() : null;
        if (normalizedId != null && !normalizedId.isEmpty() && purchaseRepositoryPort.existsById(normalizedId)) {
            throw new DuplicatePurchaseException(normalizedId);
        }

        if (pharmacyVerificationPort != null) {
            pharmacyVerificationPort.verifyPharmacyExists(command.pharmacyId());
        }

        List<PurchaseItem> items = command.items() == null
                ? List.of()
                : command.items().stream()
                        .map(item -> new PurchaseItem(
                                null,
                                item.productId(),
                                item.name(),
                                item.category(),
                                item.qty(),
                                item.unitPrice()
                        ))
                        .toList();

        Purchase purchase = new Purchase(
                normalizedId,
                command.companyId(),
                command.pharmacyId(),
                command.branchId(),
                command.employeeId(),
                command.total(),
                command.occurredAt(),
                command.period(),
                PurchaseStatus.PENDING,
                command.registeredBy(),
                null,
                items
        );
        Purchase saved = purchaseRepositoryPort.save(purchase);

        if (outboxEventRepositoryPort != null) {
            Instant occurredAt = saved.getOccurredAt() != null ? saved.getOccurredAt() : Instant.now();
            String payload = serializePayload(
                    UUID.randomUUID().toString(),
                    occurredAt,
                    saved.getId(),
                    saved.getEmployeeId(),
                    saved.getTotal()
            );
            OutboxEvent event = OutboxEvent.pending(
                    saved.getId(),
                    EVENT_CONSUMPTION_REGISTERED,
                    payload,
                    occurredAt
            );
            outboxEventRepositoryPort.save(event);
        }

        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Purchase getById(String purchaseId) {
        return purchaseRepositoryPort.findById(purchaseId)
                .orElseThrow(() -> new PurchaseNotFoundException(purchaseId));
    }

    private String serializePayload(
            String messageId,
            Instant occurredAt,
            String purchaseId,
            String employeeId,
            BigDecimal amount
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messageId", messageId);
        body.put("occurredAt", occurredAt.toString());
        body.put("purchaseId", purchaseId);
        body.put("employeeId", employeeId);
        body.put("amount", amount);
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize outbox event payload", ex);
        }
    }
}