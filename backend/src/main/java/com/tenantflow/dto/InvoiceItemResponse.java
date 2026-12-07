package com.tenantflow.dto;

import com.tenantflow.entity.InvoiceItem;
import java.math.BigDecimal;

public record InvoiceItemResponse(String sku, String productName, int quantity, BigDecimal unitPrice, BigDecimal taxRate,
    BigDecimal taxAmount, BigDecimal lineTotal) {
    public static InvoiceItemResponse from(InvoiceItem item) {
        return new InvoiceItemResponse(item.getSku(), item.getProductName(), item.getQuantity(), item.getUnitPrice(),
            item.getTaxRate(), item.getTaxAmount(), item.getLineTotal());
    }
}
