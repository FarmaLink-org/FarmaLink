package com.farmalink.consumption.domain.port.out;

import com.farmalink.consumption.domain.model.Purchase;
import java.util.Optional;

public interface PurchaseRepositoryPort {
    boolean existsById(String id);
    Purchase save(Purchase purchase);
    Optional<Purchase> findById(String id);
}
