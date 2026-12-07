package com.tenantflow.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record InvoiceLineRequest(@NotNull @Positive Long productId, @NotNull @Positive Integer quantity) {}
