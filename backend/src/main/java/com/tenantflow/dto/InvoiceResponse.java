package com.tenantflow.dto;

import com.tenantflow.entity.Invoice;
import com.tenantflow.entity.InvoiceStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InvoiceResponse(Long id, String invoiceNumber, String customerName, LocalDate issuedDate, InvoiceStatus status,
    BigDecimal subtotal, BigDecimal cgstTotal, BigDecimal sgstTotal, BigDecimal grandTotal, List<InvoiceItemResponse> items) {
    public static InvoiceResponse from(Invoice invoice) {
        return new InvoiceResponse(invoice.getId(), invoice.getInvoiceNumber(), invoice.getCustomer().getName(), invoice.getIssuedDate(),
            invoice.getStatus(), invoice.getSubtotal(), invoice.getCgstTotal(), invoice.getSgstTotal(), invoice.getGrandTotal(),
            invoice.getItems().stream().map(InvoiceItemResponse::from).toList());
    }
}
