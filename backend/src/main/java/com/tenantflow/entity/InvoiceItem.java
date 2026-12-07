package com.tenantflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "invoice_items")
public class InvoiceItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional=false) private Invoice invoice;
    @ManyToOne(optional=false) private Product product;
    private String productName;
    private String sku;
    private int quantity;
    @Column(precision = 19, scale = 2)
    private BigDecimal unitPrice;
    @Column(precision = 19, scale = 2)
    private BigDecimal taxRate;
    @Column(precision = 19, scale = 2)
    private BigDecimal taxAmount;
    @Column(precision = 19, scale = 2)
    private BigDecimal lineTotal;
}
