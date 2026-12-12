package com.farmalink.workforce.application.service;

public class DuplicateEmployeeException extends RuntimeException {

    public DuplicateEmployeeException(String employeeId) {
        super("Employee already exists with id: " + employeeId);
    }
}
