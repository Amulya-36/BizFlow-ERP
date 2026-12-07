package com.tenantflow.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.util.List;

public record InvoiceRequest(@NotNull @Positive Long customerId, @NotEmpty @Size(max=100) List<@NotNull @Valid InvoiceLineRequest> items) {}
