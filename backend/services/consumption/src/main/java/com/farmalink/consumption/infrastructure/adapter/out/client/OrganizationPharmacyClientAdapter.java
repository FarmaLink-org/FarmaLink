package com.farmalink.consumption.infrastructure.adapter.out.client;

import com.farmalink.consumption.application.service.OrganizationUnavailableException;
import com.farmalink.consumption.domain.port.out.PharmacyVerificationPort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.util.Objects;
import org.springframework.web.client.RestClient;

public class OrganizationPharmacyClientAdapter implements PharmacyVerificationPort {

    private final RestClient restClient;

    public OrganizationPharmacyClientAdapter(RestClient restClient) {
        this.restClient = Objects.requireNonNull(restClient, "restClient is required");
    }

    @Override
    @CircuitBreaker(name = "organization", fallbackMethod = "fallbackVerifyPharmacy")
    @Retry(name = "organization")
    public void verifyPharmacyExists(String pharmacyId) {
        restClient.get()
                .uri("/api/v1/organizations/pharmacies/{id}", pharmacyId)
                .retrieve()
                .toBodilessEntity();
    }

    @SuppressWarnings("unused")
    private void fallbackVerifyPharmacy(String pharmacyId, Throwable throwable) {
        throw new OrganizationUnavailableException(
                "Organization service unavailable while verifying pharmacy " + pharmacyId,
                throwable
        );
    }
}