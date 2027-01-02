package com.farmalink.catalog.domain.model;

/** Criterios de búsqueda; un valor null significa "sin filtro". */
public record ProductFilter(String pharmacyId, String category, String text, Boolean active) {
}
