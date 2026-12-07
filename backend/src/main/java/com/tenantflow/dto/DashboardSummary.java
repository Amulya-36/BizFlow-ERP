package com.tenantflow.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummary(BigDecimal totalRevenue, BigDecimal pendingReceivables, BigDecimal totalExpenses,
    BigDecimal netProfit, int lowStockCount, List<DashboardMonth> monthlySeries, List<AuditActivity> recentActivity) {}
