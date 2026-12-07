package com.tenantflow.dto;

import java.math.BigDecimal;

public record DashboardMonth(String month, BigDecimal income, BigDecimal expenses) {}
