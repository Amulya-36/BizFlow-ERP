package com.tenantflow.dto;

import com.tenantflow.entity.Customer;

public record CustomerResponse(Long id, String name, String email, String phone, String gstNumber, String billingAddress) {
    public static CustomerResponse from(Customer entry) {
        return new CustomerResponse(entry.getId(), entry.getName(), entry.getEmail(), entry.getPhone(), entry.getGstNumber(), entry.getBillingAddress());
    }
}
