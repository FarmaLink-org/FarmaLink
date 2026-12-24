package com.farmalink.consumption.domain.port.out;

import com.farmalink.consumption.domain.model.PageResult;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.port.in.ListPurchasesQuery;
import java.util.Optional;

public interface PurchaseRepositoryPort {
    boolean existsById(String id);
    Purchase save(Purchase purchase);
    Optional<Purchase> findById(String id);
    PageResult<Purchase> search(ListPurchasesQuery query);
}
