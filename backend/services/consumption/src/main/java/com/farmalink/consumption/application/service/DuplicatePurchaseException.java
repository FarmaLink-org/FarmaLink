package com.farmalink.consumption.application.service;

public class DuplicatePurchaseException extends RuntimeException {

    public DuplicatePurchaseException(String purchaseId) {
        super("Purchase already exists with id: " + purchaseId);
    }
}
