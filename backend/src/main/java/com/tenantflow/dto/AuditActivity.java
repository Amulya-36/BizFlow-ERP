package com.tenantflow.dto;

import java.time.Instant;

public record AuditActivity(Long id, String userName, String action, Instant createdAt) {}
