package com.tenantflow.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseRequest(@NotBlank @Size(max=150) String vendorName, @NotBlank @Size(max=80) String category,
    @NotNull @Positive @Digits(integer=12, fraction=2) BigDecimal amount,
    @NotNull @PositiveOrZero @Digits(integer=12, fraction=2) BigDecimal gstPaid, @NotNull LocalDate expenseDate) {}
