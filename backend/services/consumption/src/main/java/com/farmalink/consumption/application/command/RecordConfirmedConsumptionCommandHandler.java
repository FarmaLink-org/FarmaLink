package com.farmalink.consumption.application.command;

import com.farmalink.consumption.domain.model.ConsumptionSummary;
import com.farmalink.consumption.domain.model.ProcessedMessage;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.port.in.RecordConfirmedConsumptionUseCase;
import com.farmalink.consumption.domain.port.out.ConsumptionSummaryRepositoryPort;
import com.farmalink.consumption.domain.port.out.ProcessedMessageRepositoryPort;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public class RecordConfirmedConsumptionCommandHandler implements RecordConfirmedConsumptionUseCase {

    public static final String EVENT_CONSUMPTION_CONFIRMED_SUMMARY = "consumption.confirmed.summary";

    private final ConsumptionSummaryRepositoryPort summaryRepositoryPort;
    private final ProcessedMessageRepositoryPort processedMessageRepositoryPort;
    private final PurchaseRepositoryPort purchaseRepositoryPort;

    public RecordConfirmedConsumptionCommandHandler(
            ConsumptionSummaryRepositoryPort summaryRepositoryPort,
            ProcessedMessageRepositoryPort processedMessageRepositoryPort,
            PurchaseRepositoryPort purchaseRepositoryPort
    ) {
        this.summaryRepositoryPort = Objects.requireNonNull(summaryRepositoryPort, "summaryRepositoryPort is required");
        this.processedMessageRepositoryPort = Objects.requireNonNull(
                processedMessageRepositoryPort,
                "processedMessageRepositoryPort is required"
        );
        this.purchaseRepositoryPort = Objects.requireNonNull(purchaseRepositoryPort, "purchaseRepositoryPort is required");
    }

    @Override
    @Transactional
    public void recordConfirmed(
            String messageId,
            String purchaseId,
            String employeeId,
            String period,
            BigDecimal amount,
            Instant occurredAt
    ) {
        if (messageId != null && !messageId.isBlank() && processedMessageRepositoryPort.existsByMessageId(messageId)) {
            return;
        }

        Purchase purchase = purchaseId != null && !purchaseId.isBlank()
                ? purchaseRepositoryPort.findById(purchaseId).orElse(null)
                : null;

        String resolvedEmployeeId = (employeeId != null && !employeeId.isBlank())
                ? employeeId
                : (purchase != null ? purchase.getEmployeeId() : null);
        if (resolvedEmployeeId == null || resolvedEmployeeId.isBlank()) {
            throw new IllegalArgumentException("employeeId is required to update consumption_summary");
        }

        Instant timestamp = occurredAt != null
                ? occurredAt
                : (purchase != null && purchase.getOccurredAt() != null ? purchase.getOccurredAt() : Instant.now());

        String resolvedPeriod = (period != null && !period.isBlank())
                ? period.trim()
                : (purchase != null && purchase.getPeriod() != null && !purchase.getPeriod().isBlank()
                        ? purchase.getPeriod().trim()
                        : DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneOffset.UTC).format(timestamp));

        BigDecimal resolvedAmount = amount != null
                ? amount
                : (purchase != null ? purchase.getTotal() : BigDecimal.ZERO);

        ConsumptionSummary summary = summaryRepositoryPort
                .findByEmployeeIdAndPeriod(resolvedEmployeeId, resolvedPeriod)
                .orElseGet(() -> new ConsumptionSummary(
                        null,
                        resolvedEmployeeId,
                        resolvedPeriod,
                        BigDecimal.ZERO,
                        timestamp
                ));

        summary.addConfirmedAmount(resolvedAmount, timestamp);
        summaryRepositoryPort.save(summary);

        if (messageId != null && !messageId.isBlank()) {
            processedMessageRepositoryPort.save(
                    new ProcessedMessage(messageId, EVENT_CONSUMPTION_CONFIRMED_SUMMARY, Instant.now())
            );
        }
    }
}