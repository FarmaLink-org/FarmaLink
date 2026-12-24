package com.farmalink.consumption.application.query;

import com.farmalink.consumption.domain.model.PageResult;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.port.in.ListPurchasesQuery;
import com.farmalink.consumption.domain.port.in.ListPurchasesUseCase;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

/** Lado de consulta (CQRS ligero): lista paginada de compras con filtros. */
public class ListPurchasesQueryService implements ListPurchasesUseCase {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private final PurchaseRepositoryPort purchaseRepositoryPort;

    public ListPurchasesQueryService(PurchaseRepositoryPort purchaseRepositoryPort) {
        this.purchaseRepositoryPort = Objects.requireNonNull(purchaseRepositoryPort, "purchaseRepositoryPort is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Purchase> list(ListPurchasesQuery query) {
        Objects.requireNonNull(query, "query is required");
        if (query.occurredFrom() != null && query.occurredTo() != null
                && !query.occurredFrom().isBefore(query.occurredTo())) {
            throw new IllegalArgumentException("'from' must be before 'to'");
        }
        int page = Math.max(query.page(), 0);
        int size = query.size() <= 0 ? DEFAULT_PAGE_SIZE : Math.min(query.size(), MAX_PAGE_SIZE);
        return purchaseRepositoryPort.search(
                new ListPurchasesQuery(
                        blankToNull(query.companyId()),
                        blankToNull(query.pharmacyId()),
                        blankToNull(query.employeeId()),
                        query.status(),
                        query.occurredFrom(),
                        query.occurredTo(),
                        page,
                        size
                )
        );
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
