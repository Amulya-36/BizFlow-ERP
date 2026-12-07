package com.tenantflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "products", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "sku"}))
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional=false) private Tenant tenant;
    private String sku;
    private String name;
    @Column(precision = 19, scale = 2)
    private BigDecimal unitPrice;
    @Column(precision = 19, scale = 2)
    private BigDecimal taxRate;
    private int stockQuantity;
    private int lowStockThreshold;
}
