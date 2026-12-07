package com.tenantflow.controller;

import com.tenantflow.dto.ExpenseRequest;
import com.tenantflow.dto.ExpenseResponse;
import com.tenantflow.exception.ApiException;
import com.tenantflow.service.ExpenseService;
import com.tenantflow.service.ReceiptScanner;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
class ExpenseController {
    private final ExpenseService expenses;
    private final ReceiptScanner scanner;
    private final Validator validator;

    @GetMapping
    List<ExpenseResponse> list() { return expenses.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ExpenseResponse create(@Valid @RequestBody ExpenseRequest input) { return expenses.save(input, false); }

    @PostMapping(value = "/scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    ExpenseResponse scan(@RequestPart("file") MultipartFile file) {
        ExpenseRequest input = scanner.scan(file);
        if (!validator.validate(input).isEmpty()) {
            throw ApiException.invalid("Some receipt fields could not be read. Enter this expense manually.");
        }
        return expenses.save(input, true);
    }
}
