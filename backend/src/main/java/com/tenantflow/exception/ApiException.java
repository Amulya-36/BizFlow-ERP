package com.tenantflow.exception;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public HttpStatus getStatus() { return status; }
    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static ApiException missing() { return new ApiException(HttpStatus.NOT_FOUND, "Record not found."); }
    public static ApiException invalid(String message) { return new ApiException(HttpStatus.BAD_REQUEST, message); }
}
