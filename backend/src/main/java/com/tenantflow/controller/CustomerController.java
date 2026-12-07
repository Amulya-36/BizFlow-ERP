package com.tenantflow.controller;

import com.tenantflow.dto.CustomerRequest;
import com.tenantflow.dto.CustomerResponse;
import com.tenantflow.entity.Customer;
import com.tenantflow.exception.ApiException;
import com.tenantflow.repository.CustomerRepository;
import com.tenantflow.repository.TenantRepository;
import com.tenantflow.security.TenantContext;
import com.tenantflow.service.AuditService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Transactional
public class CustomerController {
    private final CustomerRepository records;
    private final TenantRepository tenants;
    private final AuditService audit;

    @GetMapping
    @Transactional(readOnly = true)
    public List<CustomerResponse> list() {
        return records.findAllByTenantIdOrderByName(TenantContext.getTenantId()).stream().map(CustomerResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CustomerRequest input) {
        Customer entry = new Customer();
        entry.setTenant(tenants.lock(TenantContext.getTenantId()).orElseThrow(ApiException::missing));
        return save(entry, input, "Added customer ");
    }

    @PutMapping("/{id}")
    public CustomerResponse update(@PathVariable long id, @Valid @RequestBody CustomerRequest input) {
        return save(find(id), input, "Updated customer ");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        Customer entry = find(id);
        records.delete(entry);
        audit.record(entry.getTenant(), "Deleted customer " + entry.getName());
    }

    private Customer find(long id) {
        return records.findByIdAndTenantId(id, TenantContext.getTenantId()).orElseThrow(ApiException::missing);
    }

    private CustomerResponse save(Customer entry, CustomerRequest input, String action) {
        entry.setName(input.name());
        entry.setEmail(input.email());
        entry.setPhone(input.phone());
        entry.setGstNumber(input.gstNumber());
        entry.setBillingAddress(input.billingAddress());
        records.save(entry);
        audit.record(entry.getTenant(), action + entry.getName());
        return CustomerResponse.from(entry);
    }
}
