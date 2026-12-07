package com.tenantflow;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
class InvoiceService {
    private static final BigDecimal HALF_GST_DIVISOR = BigDecimal.valueOf(200);
    private final TenantRepository tenants;
    private final UserRepository users;
    private final CustomerRepository customers;
    private final ProductRepository products;
    private final InvoiceRepository invoices;
    private final AuditService audit;

    record Line(@NotNull @Positive Long productId, @NotNull @Positive Integer quantity) {}
    record Request(@NotNull @Positive Long customerId, @NotEmpty @Size(max=100) List<@NotNull @Valid Line> items) {}
    record Item(String sku, String productName, int quantity, BigDecimal unitPrice, BigDecimal taxRate,
        BigDecimal taxAmount, BigDecimal lineTotal) {
        static Item from(InvoiceItem item) {
            return new Item(item.sku, item.productName, item.quantity, item.unitPrice,
                item.taxRate, item.taxAmount, item.lineTotal);
        }
    }
    record View(Long id, String invoiceNumber, String customerName, LocalDate issuedDate, InvoiceStatus status,
        BigDecimal subtotal, BigDecimal cgstTotal, BigDecimal sgstTotal, BigDecimal grandTotal, List<Item> items) {
        static View from(Invoice invoice) {
            return new View(invoice.id, invoice.invoiceNumber, invoice.customer.name, invoice.issuedDate,
                invoice.status, invoice.subtotal, invoice.cgstTotal, invoice.sgstTotal, invoice.grandTotal,
                invoice.items.stream().map(Item::from).toList());
        }
    }

    @Transactional(readOnly = true)
    public List<View> list() {
        return invoices.findAllByTenantIdOrderByIdDesc(TenantContext.getTenantId()).stream().map(View::from).toList();
    }

    public View create(Request request) {
        long tenantId = TenantContext.getTenantId();
        Tenant tenant = tenants.lock(tenantId).orElseThrow(ApiException::missing);
        Customer customer = customers.findByIdAndTenantId(request.customerId(), tenantId).orElseThrow(ApiException::missing);
        User author = users.findByIdAndTenantIdAndActiveTrue(TenantContext.getUserId(), tenantId)
            .orElseThrow(ApiException::missing);

        Map<Long, Long> quantities = new TreeMap<>();
        for (Line line : request.items()) {
            quantities.merge(line.productId(), line.quantity().longValue(), Long::sum);
        }
        Invoice invoice = new Invoice();
        invoice.tenant = tenant;
        invoice.customer = customer;
        invoice.createdBy = author;
        invoice.issuedDate = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        invoice.status = InvoiceStatus.PENDING;
        invoice.subtotal = BigDecimal.ZERO;
        invoice.cgstTotal = BigDecimal.ZERO;

        for (var requested : quantities.entrySet()) {
            Product product = products.findByIdAndTenantId(requested.getKey(), tenantId).orElseThrow(ApiException::missing);
            if (product.stockQuantity < requested.getValue()) {
                throw new InsufficientStockException(product.name);
            }
            int quantity = requested.getValue().intValue();
            product.stockQuantity -= quantity;
            BigDecimal base = product.unitPrice.multiply(BigDecimal.valueOf(quantity));
            BigDecimal halfTax = base.multiply(product.taxRate).divide(HALF_GST_DIVISOR, 2, RoundingMode.HALF_UP);
            InvoiceItem item = new InvoiceItem();
            item.invoice = invoice;
            item.product = product;
            item.productName = product.name;
            item.sku = product.sku;
            item.quantity = quantity;
            item.unitPrice = product.unitPrice;
            item.taxRate = product.taxRate;
            item.taxAmount = halfTax.add(halfTax);
            item.lineTotal = base.add(item.taxAmount);
            invoice.items.add(item);
            invoice.subtotal = invoice.subtotal.add(base);
            invoice.cgstTotal = invoice.cgstTotal.add(halfTax);
        }

        invoice.sgstTotal = invoice.cgstTotal;
        invoice.grandTotal = invoice.subtotal.add(invoice.cgstTotal).add(invoice.sgstTotal);
        invoice.sequenceNumber = invoices.lastSequence(tenantId) + 1;
        invoice.invoiceNumber = String.format(Locale.ROOT, "INV-%04d", invoice.sequenceNumber);
        invoices.save(invoice);
        audit.record(tenant, "Created invoice " + invoice.invoiceNumber);
        return View.from(invoice);
    }

    public View pay(long id) {
        tenants.lock(TenantContext.getTenantId()).orElseThrow(ApiException::missing);
        Invoice invoice = find(id);
        if (invoice.status != InvoiceStatus.PAID) {
            invoice.status = InvoiceStatus.PAID;
            audit.record(invoice.tenant, "Marked " + invoice.invoiceNumber + " paid");
        }
        return View.from(invoice);
    }

    @Transactional(readOnly = true)
    public byte[] pdf(long id) {
        return InvoicePdf.render(find(id));
    }

    private Invoice find(long id) {
        return invoices.findByIdAndTenantId(id, TenantContext.getTenantId()).orElseThrow(ApiException::missing);
    }
}
