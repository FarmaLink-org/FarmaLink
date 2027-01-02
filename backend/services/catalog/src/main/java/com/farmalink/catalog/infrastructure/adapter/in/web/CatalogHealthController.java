package com.farmalink.catalog.infrastructure.adapter.in.web;

import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogHealthController {

    private final String service;
    private final String version;
    private final String environment;

    public CatalogHealthController(
            @Value("${app.service.name}") String service,
            @Value("${app.service.version}") String version,
            @Value("${app.service.environment}") String environment
    ) {
        this.service = service;
        this.version = version;
        this.environment = environment;
    }

    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse(service, version, environment, "UP", Instant.now());
    }

    public record HealthResponse(String service, String version, String environment, String status, Instant timestamp) {
    }
}
