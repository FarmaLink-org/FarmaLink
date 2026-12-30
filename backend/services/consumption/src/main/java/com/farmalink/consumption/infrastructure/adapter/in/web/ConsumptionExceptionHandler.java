package com.farmalink.consumption.infrastructure.adapter.in.web;

import com.farmalink.consumption.application.service.DuplicatePurchaseException;
import com.farmalink.consumption.application.service.OrganizationUnavailableException;
import com.farmalink.consumption.application.service.PurchaseNotFoundException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ConsumptionExceptionHandler {

    @ExceptionHandler(PurchaseNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(PurchaseNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("PURCHASE_NOT_FOUND", ex.getMessage(), Instant.now()));
    }

    @ExceptionHandler(DuplicatePurchaseException.class)
    public ResponseEntity<ErrorResponse> handleConflict(DuplicatePurchaseException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("DUPLICATE_PURCHASE", ex.getMessage(), Instant.now()));
    }

    @ExceptionHandler(OrganizationUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleOrganizationUnavailable(OrganizationUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponse("ORGANIZATION_UNAVAILABLE", ex.getMessage(), Instant.now()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse("FORBIDDEN", ex.getMessage(), Instant.now()));
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("INVALID_REQUEST", ex.getMessage(), Instant.now()));
    }
}