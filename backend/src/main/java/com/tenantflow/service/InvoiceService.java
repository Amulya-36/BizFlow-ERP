package com.tenantflow.service;

import com.tenantflow.dto.InvoiceLineRequest;
import com.tenantflow.dto.InvoiceRequest;
import com.tenantflow.dto.InvoiceResponse;
import com.tenantflow.entity.Customer;
import com.tenantflow.entity.Invoice;
import com.tenantflow.entity.InvoiceItem;
import com.tenantflow.entity.InvoiceStatus;
import com.tenantflow.entity.Product;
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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class InvoiceService {
    private static final BigDecimal HALF_GST_DIVISOR = BigDecimal.valueOf(200);
    private final TenantRepository tenants;
    private final UserRepository users;
    private final CustomerRepository customers;
    private final ProductRepository products;
    private final InvoiceRepository invoices;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public List<InvoiceResponse> list() {
        return invoices.findAllByTenantIdOrderByIdDesc(TenantContext.getTenantId()).stream().map(InvoiceResponse::from).toList();
    }

    public InvoiceResponse create(InvoiceRequest request) {
        long tenantId = TenantContext.getTenantId();
        Tenant tenant = tenants.lock(tenantId).orElseThrow(ApiException::missing);
        Customer customer = customers.findByIdAndTenantId(request.customerId(), tenantId).orElseThrow(ApiException::missing);
        User author = users.findByIdAndTenantIdAndActiveTrue(TenantContext.getUserId(), tenantId)
            .orElseThrow(ApiException::missing);

        Map<Long, Long> quantities = new TreeMap<>();
        for (InvoiceLineRequest line : request.items()) {
            quantities.merge(line.productId(), line.quantity().longValue(), Long::sum);
        }
        Invoice invoice = new Invoice();
        invoice.setTenant(tenant);
        invoice.setCustomer(customer);
        invoice.setCreatedBy(author);
        invoice.setIssuedDate(LocalDate.now(ZoneId.of("Asia/Kolkata")));
        invoice.setStatus(InvoiceStatus.PENDING);
        invoice.setSubtotal(BigDecimal.ZERO);
        invoice.setCgstTotal(BigDecimal.ZERO);

        for (var requested : quantities.entrySet()) {
            Product product = products.findByIdAndTenantId(requested.getKey(), tenantId).orElseThrow(ApiException::missing);
            if (product.getStockQuantity() < requested.getValue()) {
                throw new InsufficientStockException(product.getName());
            }
            int quantity = requested.getValue().intValue();
            product.setStockQuantity(product.getStockQuantity() - quantity);
            BigDecimal base = product.getUnitPrice().multiply(BigDecimal.valueOf(quantity));
            BigDecimal halfTax = base.multiply(product.getTaxRate()).divide(HALF_GST_DIVISOR, 2, RoundingMode.HALF_UP);
            InvoiceItem item = new InvoiceItem();
            item.setInvoice(invoice);
            item.setProduct(product);
            item.setProductName(product.getName());
            item.setSku(product.getSku());
            item.setQuantity(quantity);
            item.setUnitPrice(product.getUnitPrice());
            item.setTaxRate(product.getTaxRate());
            item.setTaxAmount(halfTax.add(halfTax));
            item.setLineTotal(base.add(item.getTaxAmount()));
            invoice.getItems().add(item);
            invoice.setSubtotal(invoice.getSubtotal().add(base));
            invoice.setCgstTotal(invoice.getCgstTotal().add(halfTax));
        }

        invoice.setSgstTotal(invoice.getCgstTotal());
        invoice.setGrandTotal(invoice.getSubtotal().add(invoice.getCgstTotal()).add(invoice.getSgstTotal()));
        invoice.setSequenceNumber(invoices.lastSequence(tenantId) + 1);
        invoice.setInvoiceNumber(String.format(Locale.ROOT, "INV-%04d", invoice.getSequenceNumber()));
        invoices.save(invoice);
        audit.record(tenant, "Created invoice " + invoice.getInvoiceNumber());
        return InvoiceResponse.from(invoice);
    }

    public InvoiceResponse pay(long id) {
        tenants.lock(TenantContext.getTenantId()).orElseThrow(ApiException::missing);
        Invoice invoice = find(id);
        if (invoice.getStatus() != InvoiceStatus.PAID) {
            invoice.setStatus(InvoiceStatus.PAID);
            audit.record(invoice.getTenant(), "Marked " + invoice.getInvoiceNumber() + " paid");
        }
        return InvoiceResponse.from(invoice);
    }

    @Transactional(readOnly = true)
    public byte[] pdf(long id) {
        return InvoicePdf.render(find(id));
    }

    private Invoice find(long id) {
        return invoices.findByIdAndTenantId(id, TenantContext.getTenantId()).orElseThrow(ApiException::missing);
    }
}
