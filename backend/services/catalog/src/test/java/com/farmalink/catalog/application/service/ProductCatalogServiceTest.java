package com.farmalink.catalog.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.farmalink.catalog.domain.model.Product;
import com.farmalink.catalog.domain.model.ProductFilter;
import com.farmalink.catalog.domain.port.out.ProductRepositoryPort;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ProductCatalogServiceTest {

    private final ProductRepositoryPort repository = mock(ProductRepositoryPort.class);
    private final ProductCatalogService service = new ProductCatalogService(repository);
    private final Product product = new Product(
            "PR-1", "PHA-1", "MED-1", "Paracetamol", "Analgésicos", new BigDecimal("2.80"), 10, false, true);

    @Test
    void updatesPriceStockAndStatusOfOwnProduct() {
        when(repository.findById("PR-1")).thenReturn(Optional.of(product));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Product updated = service.updateInventory("PR-1", "PHA-1", new BigDecimal("3.5"), 4, false);

        assertEquals(new BigDecimal("3.50"), updated.price());
        assertEquals(4, updated.stock());
        assertEquals(false, updated.active());
        assertEquals("Paracetamol", updated.name());
    }

    @Test
    void hidesProductsOfAnotherPharmacy() {
        when(repository.findById("PR-1")).thenReturn(Optional.of(product));

        assertThrows(ProductNotFoundException.class,
                () -> service.updateInventory("PR-1", "PHA-2", BigDecimal.ONE, 1, true));
        verify(repository, never()).save(any());
    }

    @Test
    void rejectsInvalidPriceAndStock() {
        when(repository.findById("PR-1")).thenReturn(Optional.of(product));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateInventory("PR-1", "PHA-1", BigDecimal.ZERO, 1, true));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateInventory("PR-1", "PHA-1", BigDecimal.ONE, -1, true));
    }

    @Test
    void rejectsOversizedPages() {
        ProductFilter filter = new ProductFilter(null, null, null, null);

        assertThrows(IllegalArgumentException.class, () -> service.search(filter, 0, 101));
    }
}
