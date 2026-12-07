package com.tenantflow.dto;

import com.tenantflow.entity.Product;
import java.math.BigDecimal;

public record ProductResponse(Long id, String sku, String name, BigDecimal unitPrice, BigDecimal taxRate, Integer stockQuantity, Integer lowStockThreshold) {
    public static ProductResponse from(Product entry) {
        return new ProductResponse(entry.getId(), entry.getSku(), entry.getName(), entry.getUnitPrice(), entry.getTaxRate(), entry.getStockQuantity(), entry.getLowStockThreshold());
    }
}
