package com.farmalink.consumption.application.command;

import com.farmalink.consumption.application.service.ConsumptionPurchaseService;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseCommand;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseUseCase;
import java.util.Objects;

public class RegisterPurchaseCommandHandler implements RegisterPurchaseUseCase {

    private final ConsumptionPurchaseService purchaseService;

    public RegisterPurchaseCommandHandler(ConsumptionPurchaseService purchaseService) {
        this.purchaseService = Objects.requireNonNull(purchaseService, "purchaseService is required");
    }

    @Override
    public Purchase register(RegisterPurchaseCommand command) {
        return purchaseService.register(command);
    }
}