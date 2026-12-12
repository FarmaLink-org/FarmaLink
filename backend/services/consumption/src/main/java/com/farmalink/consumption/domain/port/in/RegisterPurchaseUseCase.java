package com.farmalink.consumption.domain.port.in;

import com.farmalink.consumption.domain.model.Purchase;

public interface RegisterPurchaseUseCase {
    Purchase register(RegisterPurchaseCommand command);
}
