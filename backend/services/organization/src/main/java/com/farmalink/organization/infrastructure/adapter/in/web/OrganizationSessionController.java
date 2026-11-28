package com.farmalink.organization.infrastructure.adapter.in.web;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/organizations/auth")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class OrganizationSessionController {

    public record SessionContextRequest(
            String username,
            String role,
            String tenantId
    ) {}

    public record OrganizationContextResponse(
            String role,
            String tenantId,
            String scopeTitle,
            List<String> allowedModules,
            Instant syncedAt
    ) {}

    @PostMapping("/session")
    public ResponseEntity<OrganizationContextResponse> registerSessionContext(
            @RequestBody SessionContextRequest request
    ) {
        String normalizedRole = request.role() == null ? "COMPANY" : request.role().trim().toUpperCase();
        String tenant = (request.tenantId() == null || request.tenantId().isBlank())
                ? "DEFAULT-TENANT"
                : request.tenantId().trim();

        return switch (normalizedRole) {
            case "PHARMACY" -> ResponseEntity.ok(new OrganizationContextResponse(
                    "PHARMACY",
                    tenant,
                    "Operación en Sucursal y Validación de Cupos",
                    List.of("dashboard", "consumption", "campaigns"),
                    Instant.now()
            ));
            case "ADMIN" -> ResponseEntity.ok(new OrganizationContextResponse(
                    "ADMIN",
                    tenant,
                    "Administración Global Multiempresa y Convenios",
                    List.of("dashboard", "agreements", "campaigns", "identity-ad"),
                    Instant.now()
            ));
            default -> ResponseEntity.ok(new OrganizationContextResponse(
                    "COMPANY",
                    tenant,
                    "Gestión RR.HH., Cupos, Desvinculaciones y Conciliación de Nómina",
                    List.of("dashboard", "employees-quota", "consumption", "campaigns"),
                    Instant.now()
            ));
        };
    }
}