package com.farmalink.consumption.domain.port.in;

import com.farmalink.consumption.domain.model.Purchase;

public interface GetPurchaseUseCase {
    Purchase getById(String purchaseId);
}
