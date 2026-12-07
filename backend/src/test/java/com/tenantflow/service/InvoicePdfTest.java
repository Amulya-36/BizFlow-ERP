package com.tenantflow.service;

import com.tenantflow.entity.Customer;
import com.tenantflow.entity.Invoice;
import com.tenantflow.entity.InvoiceStatus;
import com.tenantflow.entity.Tenant;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoicePdfTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "36ABCDE1234F1Z5"})
    void printsBuyerGstinOnlyWhenPresent(String gstNumber) throws Exception {
        Tenant supplier = new Tenant();
        supplier.setCompanyName("Ramesh Electronics");
        supplier.setGstNumber("29ABCDE1234F1Z5");

        Customer buyer = new Customer();
        buyer.setName("Anil Kumar");
        buyer.setBillingAddress("Karimnagar, Telangana");
        buyer.setPhone("9000012000");
        buyer.setGstNumber(gstNumber);

        Invoice invoice = new Invoice();
        invoice.setTenant(supplier);
        invoice.setCustomer(buyer);
        invoice.setInvoiceNumber("INV-0001");
        invoice.setIssuedDate(LocalDate.of(2026, 12, 7));
        invoice.setStatus(InvoiceStatus.PENDING);
        invoice.setSubtotal(BigDecimal.ZERO);
        invoice.setCgstTotal(BigDecimal.ZERO);
        invoice.setSgstTotal(BigDecimal.ZERO);
        invoice.setGrandTotal(BigDecimal.ZERO);

        try (var pdf = Loader.loadPDF(InvoicePdf.render(invoice))) {
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains("GSTIN: " + supplier.getGstNumber()));
            assertTrue(text.contains(buyer.getPhone()));
            boolean hasBuyerGstin = gstNumber != null && !gstNumber.isBlank();
            assertEquals(hasBuyerGstin ? 2 : 1, text.split("GSTIN:", -1).length - 1);
            if (hasBuyerGstin) assertTrue(text.contains("GSTIN: " + gstNumber));
        }
    }
}
