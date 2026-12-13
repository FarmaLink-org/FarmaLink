package com.farmalink.consumption.domain.port.out;

public interface PharmacyVerificationPort {
    void verifyPharmacyExists(String pharmacyId);
}