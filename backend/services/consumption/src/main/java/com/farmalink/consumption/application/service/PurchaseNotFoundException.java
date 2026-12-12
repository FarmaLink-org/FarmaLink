package com.farmalink.consumption.application.service;

public class PurchaseNotFoundException extends RuntimeException {

    public PurchaseNotFoundException(String purchaseId) {
        super("Purchase not found with id: " + purchaseId);
    }
}
