package com.tenantflow;

import java.time.Instant;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
class ApiErrors {
    static Map<String, Object> body(HttpStatus status, String message) {
        return Map.of("timestamp", Instant.now(), "status", status.value(),
            "error", status.getReasonPhrase(), "message", message);
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<?> api(ApiException error) { return response(error.status, error.getMessage()); }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> validation(MethodArgumentNotValidException error) {
        var field = error.getBindingResult().getFieldError();
        return response(HttpStatus.BAD_REQUEST, field == null ? "Check the submitted values."
            : field.getField() + " " + field.getDefaultMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<?> invalidJson() { return response(HttpStatus.BAD_REQUEST, "Invalid request body."); }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ResponseEntity<?> missingPart() { return response(HttpStatus.BAD_REQUEST, "Select a receipt file to upload."); }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<?> invalidParameter() { return response(HttpStatus.BAD_REQUEST, "Invalid request parameter."); }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<?> tooLarge() { return response(HttpStatus.CONTENT_TOO_LARGE, "Upload a receipt of 8 MB or less."); }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> conflict() { return response(HttpStatus.CONFLICT, "A unique value is already in use or the record is referenced."); }

    private ResponseEntity<?> response(HttpStatus status, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body(status, message));
    }
}

class ApiException extends RuntimeException {
    final HttpStatus status;
    ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    static ApiException missing() { return new ApiException(HttpStatus.NOT_FOUND, "Record not found."); }
    static ApiException invalid(String message) { return new ApiException(HttpStatus.BAD_REQUEST, message); }
}

class InsufficientStockException extends ApiException {
    InsufficientStockException(String product) {
        super(HttpStatus.CONFLICT, "Insufficient stock for " + product + ".");
    }
}
