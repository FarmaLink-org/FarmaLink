package com.farmalink.consumption.application.service;

public class OrganizationUnavailableException extends RuntimeException {

    public OrganizationUnavailableException(String message) {
        super(message);
    }

    public OrganizationUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}