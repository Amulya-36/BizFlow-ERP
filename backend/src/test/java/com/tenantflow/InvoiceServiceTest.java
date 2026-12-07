package com.tenantflow;

import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvoiceServiceTest {
    private final TenantRepository tenants = mock(TenantRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final InvoiceRepository invoices = mock(InvoiceRepository.class);
    private final InvoiceService service = new InvoiceService(tenants, users, customers, products, invoices, mock(AuditService.class));
    private final InvoiceService.Request request = new InvoiceService.Request(3L,
        List.of(new InvoiceService.Line(4L, 2), new InvoiceService.Line(4L, 1)));
    private final Product product = new Product();

    @BeforeEach
    void context() {
        TenantContext.set(new TenantContext.Identity(1, 2, "Admin", Role.ADMIN));
        when(tenants.lock(1)).thenReturn(Optional.of(new Tenant()));
        when(customers.findByIdAndTenantId(3, 1)).thenReturn(Optional.of(new Customer()));
        when(users.findByIdAndTenantIdAndActiveTrue(2, 1)).thenReturn(Optional.of(new User()));
        product.name = "Cable";
        product.unitPrice = new BigDecimal("100.00");
        product.taxRate = new BigDecimal("18.00");
        product.stockQuantity = 10;
    }

    @AfterEach
    void clear() { TenantContext.clear(); }

    @Test
    void deductsAggregateQuantityAndSplitsTax() {
        when(products.findByIdAndTenantId(4, 1)).thenReturn(Optional.of(product));
        var invoice = service.create(request);
        assertEquals(7, product.stockQuantity);
        assertEquals("INV-0001", invoice.invoiceNumber());
        assertEquals(new BigDecimal("27.00"), invoice.cgstTotal());
        assertEquals(new BigDecimal("27.00"), invoice.sgstTotal());
        assertEquals(new BigDecimal("354.00"), invoice.grandTotal());
    }

    @Test
    void rejectsInsufficientStock() {
        product.stockQuantity = 2;
        when(products.findByIdAndTenantId(4, 1)).thenReturn(Optional.of(product));
        assertThrows(InsufficientStockException.class, () -> service.create(request));
        assertEquals(2, product.stockQuantity);
        verifyNoInteractions(invoices);
    }

    @Test
    void foreignProductAndInvoiceAreNotVisible() {
        when(products.findByIdAndTenantId(4, 99)).thenReturn(Optional.of(product));
        when(invoices.findByIdAndTenantId(11, 99)).thenReturn(Optional.of(new Invoice()));
        assertEquals(404, assertThrows(ApiException.class, () -> service.create(request)).status.value());
        assertEquals(404, assertThrows(ApiException.class, () -> service.pdf(11)).status.value());
        verify(products).findByIdAndTenantId(4, 1);
        verify(invoices).findByIdAndTenantId(11, 1);
        verifyNoMoreInteractions(products, invoices);
        assertEquals(10, product.stockQuantity);
    }
}
