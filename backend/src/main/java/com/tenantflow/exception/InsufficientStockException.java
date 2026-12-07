package com.tenantflow.exception;

import org.springframework.http.HttpStatus;

public class InsufficientStockException extends ApiException {
    public InsufficientStockException(String product) {
        super(HttpStatus.CONFLICT, "Insufficient stock for " + product + ".");
    }
}
