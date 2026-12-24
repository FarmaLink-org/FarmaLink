package com.farmalink.consumption.application.query;

import com.farmalink.consumption.domain.model.PageResult;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import com.farmalink.consumption.domain.port.in.ListPurchasesQuery;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ListPurchasesQueryServiceTest {

    @Test
    void shouldNormalizeFiltersAndClampPaging() {
        PurchaseRepositoryPort repositoryPort = mock(PurchaseRepositoryPort.class);
        when(repositoryPort.search(any())).thenReturn(new PageResult<Purchase>(List.of(), 0, 100, 0));
        ListPurchasesQueryService service = new ListPurchasesQueryService(repositoryPort);

        service.list(new ListPurchasesQuery(
                " COMP-01 ", "  ", " EMP-01 ", PurchaseStatus.PENDING, null, null, -1, 999
        ));

        ArgumentCaptor<ListPurchasesQuery> captor = ArgumentCaptor.forClass(ListPurchasesQuery.class);
        verify(repositoryPort).search(captor.capture());
        ListPurchasesQuery sent = captor.getValue();
        assertEquals("COMP-01", sent.companyId());
        assertNull(sent.pharmacyId());
        assertEquals("EMP-01", sent.employeeId());
        assertEquals(PurchaseStatus.PENDING, sent.status());
        assertEquals(0, sent.page());
        assertEquals(100, sent.size());
    }

    @Test
    void shouldUseDefaultPageSizeWhenSizeIsNotPositive() {
        PurchaseRepositoryPort repositoryPort = mock(PurchaseRepositoryPort.class);
        when(repositoryPort.search(any())).thenReturn(new PageResult<Purchase>(List.of(), 0, 20, 0));
        ListPurchasesQueryService service = new ListPurchasesQueryService(repositoryPort);

        service.list(new ListPurchasesQuery(null, null, null, null, null, null, 0, 0));

        ArgumentCaptor<ListPurchasesQuery> captor = ArgumentCaptor.forClass(ListPurchasesQuery.class);
        verify(repositoryPort).search(captor.capture());
        assertEquals(ListPurchasesQueryService.DEFAULT_PAGE_SIZE, captor.getValue().size());
    }

    @Test
    void shouldRejectInvertedDateRange() {
        PurchaseRepositoryPort repositoryPort = mock(PurchaseRepositoryPort.class);
        ListPurchasesQueryService service = new ListPurchasesQueryService(repositoryPort);

        assertThrows(IllegalArgumentException.class, () -> service.list(new ListPurchasesQuery(
                null, null, null, null,
                Instant.parse("2026-12-10T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z"),
                0, 20
        )));

        verify(repositoryPort, never()).search(any());
    }
}
