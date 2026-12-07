package com.tenantflow.service;

import com.tenantflow.dto.InvoiceLineRequest;
import com.tenantflow.dto.InvoiceRequest;
import com.tenantflow.entity.Customer;
import com.tenantflow.entity.Invoice;
import com.tenantflow.entity.Product;
import com.tenantflow.entity.Role;
import com.tenantflow.entity.Tenant;
import com.tenantflow.entity.User;
import com.tenantflow.exception.ApiException;
import com.tenantflow.exception.InsufficientStockException;
import com.tenantflow.repository.CustomerRepository;
import com.tenantflow.repository.InvoiceRepository;
import com.tenantflow.repository.ProductRepository;
import com.tenantflow.repository.TenantRepository;
import com.tenantflow.repository.UserRepository;
import com.tenantflow.security.TenantContext;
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
    private final InvoiceRequest request = new InvoiceRequest(3L,
        List.of(new InvoiceLineRequest(4L, 2), new InvoiceLineRequest(4L, 1)));
    private final Product product = new Product();

    @BeforeEach
    void context() {
        TenantContext.set(new TenantContext.Identity(1, 2, "Admin", Role.ADMIN));
        when(tenants.lock(1)).thenReturn(Optional.of(new Tenant()));
        when(customers.findByIdAndTenantId(3, 1)).thenReturn(Optional.of(new Customer()));
        when(users.findByIdAndTenantIdAndActiveTrue(2, 1)).thenReturn(Optional.of(new User()));
        product.setName("Cable");
        product.setUnitPrice(new BigDecimal("100.00"));
        product.setTaxRate(new BigDecimal("18.00"));
        product.setStockQuantity(10);
    }

    @AfterEach
    void clear() { TenantContext.clear(); }

    @Test
    void deductsAggregateQuantityAndSplitsTax() {
        when(products.findByIdAndTenantId(4, 1)).thenReturn(Optional.of(product));
        var invoice = service.create(request);
        assertEquals(7, product.getStockQuantity());
        assertEquals("INV-0001", invoice.invoiceNumber());
        assertEquals(new BigDecimal("27.00"), invoice.cgstTotal());
        assertEquals(new BigDecimal("27.00"), invoice.sgstTotal());
        assertEquals(new BigDecimal("354.00"), invoice.grandTotal());
    }

    @Test
    void rejectsInsufficientStock() {
        product.setStockQuantity(2);
        when(products.findByIdAndTenantId(4, 1)).thenReturn(Optional.of(product));
        assertThrows(InsufficientStockException.class, () -> service.create(request));
        assertEquals(2, product.getStockQuantity());
        verifyNoInteractions(invoices);
    }

    @Test
    void foreignProductAndInvoiceAreNotVisible() {
        when(products.findByIdAndTenantId(4, 99)).thenReturn(Optional.of(product));
        when(invoices.findByIdAndTenantId(11, 99)).thenReturn(Optional.of(new Invoice()));
        assertEquals(404, assertThrows(ApiException.class, () -> service.create(request)).getStatus().value());
        assertEquals(404, assertThrows(ApiException.class, () -> service.pdf(11)).getStatus().value());
        verify(products).findByIdAndTenantId(4, 1);
        verify(invoices).findByIdAndTenantId(11, 1);
        verifyNoMoreInteractions(products, invoices);
        assertEquals(10, product.getStockQuantity());
    }
}
