package com.tenantflow.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductRequest(@NotBlank @Size(max=50) String sku, @NotBlank @Size(max=150) String name, @NotNull @PositiveOrZero @Digits(integer=12, fraction=2) BigDecimal unitPrice, @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3, fraction=2) BigDecimal taxRate, @NotNull @PositiveOrZero Integer stockQuantity, @NotNull @PositiveOrZero Integer lowStockThreshold) {}
