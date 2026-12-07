package com.tenantflow;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "invoice_items")
public class InvoiceItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional=false) Invoice invoice;
    @ManyToOne(optional=false) Product product;
    String productName;
    String sku;
    int quantity;
    @Column(precision = 19, scale = 2)
    BigDecimal unitPrice;
    @Column(precision = 19, scale = 2)
    BigDecimal taxRate;
    @Column(precision = 19, scale = 2)
    BigDecimal taxAmount;
    @Column(precision = 19, scale = 2)
    BigDecimal lineTotal;
}
