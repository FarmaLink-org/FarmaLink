package com.farmalink.consumption.domain.port.in;

import com.farmalink.consumption.domain.model.PurchaseStatus;
import java.time.Instant;

/**
 * Filtros de la lista de compras. Los campos nulos o vacíos no filtran.
 * {@code occurredFrom} es inclusivo y {@code occurredTo} es exclusivo.
 */
public record ListPurchasesQuery(
        String companyId,
        String pharmacyId,
        String employeeId,
        PurchaseStatus status,
        Instant occurredFrom,
        Instant occurredTo,
        int page,
        int size
) {
}
