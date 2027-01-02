package com.farmalink.catalog.infrastructure.adapter.in.web;

import com.farmalink.catalog.domain.model.PageResult;
import java.util.List;

public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    static <T> PageResponse<T> from(PageResult<T> result) {
        return new PageResponse<>(
                result.items(), result.page(), result.size(), result.totalElements(), result.totalPages());
    }
}
