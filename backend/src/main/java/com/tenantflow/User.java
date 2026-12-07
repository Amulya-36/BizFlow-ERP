package com.tenantflow;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional=false) Tenant tenant;
    String name;
    @Column(nullable=false, unique=true) String email;
    String passwordHash;
    @Enumerated(EnumType.STRING) Role role;
    boolean active = true;
    Instant createdAt = Instant.now();
}
