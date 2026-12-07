package com.tenantflow.controller;

import com.tenantflow.dto.AuditActivity;
import com.tenantflow.dto.DashboardMonth;
import com.tenantflow.dto.DashboardSummary;
import com.tenantflow.entity.InvoiceStatus;
import com.tenantflow.repository.AuditLogRepository;
import com.tenantflow.repository.ExpenseRepository;
import com.tenantflow.repository.InvoiceRepository;
import com.tenantflow.repository.ProductRepository;
import com.tenantflow.security.TenantContext;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.function.Function;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
class DashboardController {
    private final InvoiceRepository invoices;
    private final ExpenseRepository expenses;
    private final ProductRepository products;
    private final AuditLogRepository audit;

    @GetMapping("/summary")
    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        long tenantId = TenantContext.getTenantId();
        var allInvoices = invoices.findAllByTenantIdOrderByIdDesc(tenantId);
        var paid = allInvoices.stream().filter(i -> i.getStatus() == InvoiceStatus.PAID).toList();
        var pending = allInvoices.stream().filter(i -> i.getStatus() == InvoiceStatus.PENDING).toList();
        var costs = expenses.findAllByTenantIdOrderByExpenseDateDescIdDesc(tenantId);
        BigDecimal revenue = sum(paid, i -> i.getGrandTotal());
        BigDecimal totalExpenses = sum(costs, e -> e.getAmount());
        YearMonth current = YearMonth.now(ZoneId.of("Asia/Kolkata"));
        List<DashboardMonth> series = new ArrayList<>();
        for (int offset = 5; offset >= 0; offset--) {
            YearMonth month = current.minusMonths(offset);
            series.add(new DashboardMonth(month.toString(),
                sum(paid.stream().filter(i -> YearMonth.from(i.getIssuedDate()).equals(month)).toList(), i -> i.getGrandTotal()),
                sum(costs.stream().filter(e -> YearMonth.from(e.getExpenseDate()).equals(month)).toList(), e -> e.getAmount())));
        }
        var activity = audit.findTop10ByTenantIdOrderByCreatedAtDescIdDesc(tenantId).stream()
            .map(log -> new AuditActivity(log.getId(), log.getUserName(), log.getAction(), log.getCreatedAt())).toList();
        return new DashboardSummary(revenue, sum(pending, i -> i.getGrandTotal()), totalExpenses, revenue.subtract(totalExpenses),
            products.lowStock(tenantId).size(), series, activity);
    }

    private static <T> BigDecimal sum(List<T> values, Function<T, BigDecimal> amount) {
        return values.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
