package com.tenantflow;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Transactional
class CustomerController {
    private final CustomerRepository records;
    private final TenantRepository tenants;
    private final AuditService audit;

    record Input(@NotBlank @Size(max=150) String name, @Email @Size(max=254) String email, @Size(max=30) String phone, @Size(max=15) String gstNumber, @Size(max=255) String billingAddress) {}
    record View(Long id, String name, String email, String phone, String gstNumber, String billingAddress) {
        static View from(Customer entry) {
            return new View(entry.id, entry.name, entry.email, entry.phone, entry.gstNumber, entry.billingAddress);
        }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<View> list() {
        return records.findAllByTenantIdOrderByName(TenantContext.getTenantId()).stream().map(View::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public View create(@Valid @RequestBody Input input) {
        Customer entry = new Customer();
        entry.tenant = tenants.lock(TenantContext.getTenantId()).orElseThrow(ApiException::missing);
        return save(entry, input, "Added customer ");
    }

    @PutMapping("/{id}")
    public View update(@PathVariable long id, @Valid @RequestBody Input input) {
        return save(find(id), input, "Updated customer ");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        Customer entry = find(id);
        records.delete(entry);
        audit.record(entry.tenant, "Deleted customer " + entry.name);
    }

    private Customer find(long id) {
        return records.findByIdAndTenantId(id, TenantContext.getTenantId()).orElseThrow(ApiException::missing);
    }

    private View save(Customer entry, Input input, String action) {
        entry.name = input.name();
        entry.email = input.email();
        entry.phone = input.phone();
        entry.gstNumber = input.gstNumber();
        entry.billingAddress = input.billingAddress();
        records.save(entry);
        audit.record(entry.tenant, action + entry.name);
        return View.from(entry);
    }
}
