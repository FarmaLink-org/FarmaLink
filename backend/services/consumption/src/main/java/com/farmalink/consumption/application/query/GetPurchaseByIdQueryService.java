package com.farmalink.consumption.application.query;

import com.farmalink.consumption.application.service.ConsumptionPurchaseService;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.port.in.GetPurchaseUseCase;
import java.util.Objects;

public class GetPurchaseByIdQueryService implements GetPurchaseUseCase {

    private final ConsumptionPurchaseService purchaseService;

    public GetPurchaseByIdQueryService(ConsumptionPurchaseService purchaseService) {
        this.purchaseService = Objects.requireNonNull(purchaseService, "purchaseService is required");
    }

    @Override
    public Purchase getById(String purchaseId) {
        return purchaseService.getById(purchaseId);
    }
}