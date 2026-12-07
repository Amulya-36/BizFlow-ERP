package com.tenantflow;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "products", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "sku"}))
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional=false) Tenant tenant;
    String sku;
    String name;
    @Column(precision = 19, scale = 2)
    BigDecimal unitPrice;
    @Column(precision = 19, scale = 2)
    BigDecimal taxRate;
    int stockQuantity;
    int lowStockThreshold;
}
