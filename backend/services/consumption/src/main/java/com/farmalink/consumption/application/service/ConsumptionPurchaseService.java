package com.farmalink.consumption.application.service;

import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseItem;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import com.farmalink.consumption.domain.port.in.GetPurchaseUseCase;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseCommand;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseUseCase;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import java.util.List;
import java.util.Objects;

public class ConsumptionPurchaseService implements RegisterPurchaseUseCase, GetPurchaseUseCase {

    private final PurchaseRepositoryPort purchaseRepositoryPort;

    public ConsumptionPurchaseService(PurchaseRepositoryPort purchaseRepositoryPort) {
        this.purchaseRepositoryPort = Objects.requireNonNull(
                purchaseRepositoryPort,
                "purchaseRepositoryPort is required"
        );
    }

    @Override
    public Purchase register(RegisterPurchaseCommand command) {
        Objects.requireNonNull(command, "command is required");
        String normalizedId = command.id() != null ? command.id().trim() : null;
        if (normalizedId != null && !normalizedId.isEmpty() && purchaseRepositoryPort.existsById(normalizedId)) {
            throw new DuplicatePurchaseException(normalizedId);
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
        return purchaseRepositoryPort.save(purchase);
    }

    @Override
    public Purchase getById(String purchaseId) {
        return purchaseRepositoryPort.findById(purchaseId)
                .orElseThrow(() -> new PurchaseNotFoundException(purchaseId));
    }
}
