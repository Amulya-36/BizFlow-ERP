package com.tenantflow;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "invoices", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "invoice_number"}))
public class Invoice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional=false) Tenant tenant;
    @ManyToOne(optional=false) Customer customer;
    @ManyToOne(optional=false) User createdBy;
    String invoiceNumber;
    long sequenceNumber;
    @Column(precision = 19, scale = 2)
    BigDecimal subtotal;
    @Column(precision = 19, scale = 2)
    BigDecimal cgstTotal;
    @Column(precision = 19, scale = 2)
    BigDecimal sgstTotal;
    @Column(precision = 19, scale = 2)
    BigDecimal grandTotal;
    @Enumerated(EnumType.STRING) InvoiceStatus status;
    LocalDate issuedDate;
    @OneToMany(mappedBy="invoice", cascade=CascadeType.ALL) @OrderBy("id ASC") List<InvoiceItem> items = new ArrayList<>();
}
