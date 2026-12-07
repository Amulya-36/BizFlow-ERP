package com.tenantflow.controller;

import com.tenantflow.dto.ProductRequest;
import com.tenantflow.dto.ProductResponse;
import com.tenantflow.entity.Product;
import com.tenantflow.exception.ApiException;
import com.tenantflow.repository.ProductRepository;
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
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Transactional
public class ProductController {
    private final ProductRepository records;
    private final TenantRepository tenants;
    private final AuditService audit;

    @GetMapping
    @Transactional(readOnly = true)
    public List<ProductResponse> list() {
        return records.findAllByTenantIdOrderByName(TenantContext.getTenantId()).stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/low-stock")
    @Transactional(readOnly = true)
    public List<ProductResponse> lowStock() {
        return records.lowStock(TenantContext.getTenantId()).stream().map(ProductResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest input) {
        Product entry = new Product();
        entry.setTenant(tenants.lock(TenantContext.getTenantId()).orElseThrow(ApiException::missing));
        return save(entry, input, "Added product ");
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable long id, @Valid @RequestBody ProductRequest input) {
        return save(find(id), input, "Updated product ");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        Product entry = find(id);
        records.delete(entry);
        audit.record(entry.getTenant(), "Deleted product " + entry.getName());
    }

    private Product find(long id) {
        return records.findByIdAndTenantId(id, TenantContext.getTenantId()).orElseThrow(ApiException::missing);
    }

    private ProductResponse save(Product entry, ProductRequest input, String action) {
        entry.setSku(input.sku());
        entry.setName(input.name());
        entry.setUnitPrice(input.unitPrice());
        entry.setTaxRate(input.taxRate());
        entry.setStockQuantity(input.stockQuantity());
        entry.setLowStockThreshold(input.lowStockThreshold());
        records.save(entry);
        audit.record(entry.getTenant(), action + entry.getName());
        return ProductResponse.from(entry);
    }
}
