package com.tenantflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TenantRegistrationRequest(@NotBlank @Size(max=150) String companyName, @Size(max=15) String gstNumber,
    @Size(max=255) String address, @Size(max=30) String phone, @NotBlank @Size(max=150) String adminName,
    @NotBlank @Email @Size(max=254) String email, @NotBlank @Size(min=8, max=72) String password) {}
