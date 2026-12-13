package com.farmalink.consumption.domain.port.in;

import com.farmalink.consumption.domain.model.PageResult;
import com.farmalink.consumption.domain.model.Purchase;

public interface ListPurchasesUseCase {
    PageResult<Purchase> list(ListPurchasesQuery query);
}
