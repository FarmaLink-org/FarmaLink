package com.farmalink.catalog.infrastructure.adapter.in.web;

import java.time.Instant;

public record ErrorResponse(String code, String message, Instant timestamp) {
}
