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
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Transactional
class ProductController {
    private final ProductRepository records;
    private final TenantRepository tenants;
    private final AuditService audit;

    record Input(@NotBlank @Size(max=50) String sku, @NotBlank @Size(max=150) String name, @NotNull @PositiveOrZero @Digits(integer=12, fraction=2) BigDecimal unitPrice, @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3, fraction=2) BigDecimal taxRate, @NotNull @PositiveOrZero Integer stockQuantity, @NotNull @PositiveOrZero Integer lowStockThreshold) {}
    record View(Long id, String sku, String name, BigDecimal unitPrice, BigDecimal taxRate, Integer stockQuantity, Integer lowStockThreshold) {
        static View from(Product entry) {
            return new View(entry.id, entry.sku, entry.name, entry.unitPrice, entry.taxRate, entry.stockQuantity, entry.lowStockThreshold);
        }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<View> list() {
        return records.findAllByTenantIdOrderByName(TenantContext.getTenantId()).stream().map(View::from).toList();
    }

    @GetMapping("/low-stock")
    @Transactional(readOnly = true)
    public List<View> lowStock() {
        return records.lowStock(TenantContext.getTenantId()).stream().map(View::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public View create(@Valid @RequestBody Input input) {
        Product entry = new Product();
        entry.tenant = tenants.lock(TenantContext.getTenantId()).orElseThrow(ApiException::missing);
        return save(entry, input, "Added product ");
    }

    @PutMapping("/{id}")
    public View update(@PathVariable long id, @Valid @RequestBody Input input) {
        return save(find(id), input, "Updated product ");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        Product entry = find(id);
        records.delete(entry);
        audit.record(entry.tenant, "Deleted product " + entry.name);
    }

    private Product find(long id) {
        return records.findByIdAndTenantId(id, TenantContext.getTenantId()).orElseThrow(ApiException::missing);
    }

    private View save(Product entry, Input input, String action) {
        entry.sku = input.sku();
        entry.name = input.name();
        entry.unitPrice = input.unitPrice();
        entry.taxRate = input.taxRate();
        entry.stockQuantity = input.stockQuantity();
        entry.lowStockThreshold = input.lowStockThreshold();
        records.save(entry);
        audit.record(entry.tenant, action + entry.name);
        return View.from(entry);
    }
}
