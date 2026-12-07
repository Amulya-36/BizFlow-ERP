package com.tenantflow.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "invoices", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "invoice_number"}))
public class Invoice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional=false) private Tenant tenant;
    @ManyToOne(optional=false) private Customer customer;
    @ManyToOne(optional=false) private User createdBy;
    private String invoiceNumber;
    private long sequenceNumber;
    @Column(precision = 19, scale = 2)
    private BigDecimal subtotal;
    @Column(precision = 19, scale = 2)
    private BigDecimal cgstTotal;
    @Column(precision = 19, scale = 2)
    private BigDecimal sgstTotal;
    @Column(precision = 19, scale = 2)
    private BigDecimal grandTotal;
    @Enumerated(EnumType.STRING) private InvoiceStatus status;
    private LocalDate issuedDate;
    @OneToMany(mappedBy="invoice", cascade=CascadeType.ALL) @OrderBy("id ASC") private List<InvoiceItem> items = new ArrayList<>();
}
