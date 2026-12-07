package com.tenantflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRequest(@NotBlank @Size(max=150) String name, @Email @Size(max=254) String email, @Size(max=30) String phone, @Size(max=15) String gstNumber, @Size(max=255) String billingAddress) {}
