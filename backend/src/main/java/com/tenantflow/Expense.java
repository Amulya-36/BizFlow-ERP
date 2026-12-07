package com.tenantflow;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "expenses")
public class Expense {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional=false) Tenant tenant;
    @ManyToOne(optional=false) User uploadedBy;
    String vendorName;
    String category;
    @Column(precision = 19, scale = 2)
    BigDecimal amount;
    @Column(precision = 19, scale = 2)
    BigDecimal gstPaid;
    LocalDate expenseDate;
    boolean aiExtracted;
}
