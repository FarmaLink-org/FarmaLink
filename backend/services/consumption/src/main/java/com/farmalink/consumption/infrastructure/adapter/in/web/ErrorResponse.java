package com.farmalink.consumption.infrastructure.adapter.in.web;

import java.time.Instant;

public record ErrorResponse(
        String code,
        String message,
        Instant timestamp
) {
}
