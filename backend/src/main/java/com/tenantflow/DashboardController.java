package com.tenantflow;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
class DashboardController {
    private final InvoiceRepository invoices;
    private final ExpenseRepository expenses;
    private final ProductRepository products;
    private final AuditRepository audit;

    record Month(String month, BigDecimal income, BigDecimal expenses) {}
    record Activity(Long id, String userName, String action, Instant createdAt) {}
    record Summary(BigDecimal totalRevenue, BigDecimal pendingReceivables, BigDecimal totalExpenses,
        BigDecimal netProfit, int lowStockCount, List<Month> monthlySeries, List<Activity> recentActivity) {}

    @GetMapping("/summary")
    @Transactional(readOnly = true)
    public Summary summary() {
        long tenantId = TenantContext.getTenantId();
        var allInvoices = invoices.findAllByTenantIdOrderByIdDesc(tenantId);
        var paid = allInvoices.stream().filter(i -> i.status == InvoiceStatus.PAID).toList();
        var pending = allInvoices.stream().filter(i -> i.status == InvoiceStatus.PENDING).toList();
        var costs = expenses.findAllByTenantIdOrderByExpenseDateDescIdDesc(tenantId);
        BigDecimal revenue = sum(paid, i -> i.grandTotal);
        BigDecimal totalExpenses = sum(costs, e -> e.amount);
        YearMonth current = YearMonth.now(ZoneId.of("Asia/Kolkata"));
        List<Month> series = new ArrayList<>();
        for (int offset = 5; offset >= 0; offset--) {
            YearMonth month = current.minusMonths(offset);
            series.add(new Month(month.toString(),
                sum(paid.stream().filter(i -> YearMonth.from(i.issuedDate).equals(month)).toList(), i -> i.grandTotal),
                sum(costs.stream().filter(e -> YearMonth.from(e.expenseDate).equals(month)).toList(), e -> e.amount)));
        }
        var activity = audit.findTop10ByTenantIdOrderByCreatedAtDescIdDesc(tenantId).stream()
            .map(log -> new Activity(log.id, log.userName, log.action, log.createdAt)).toList();
        return new Summary(revenue, sum(pending, i -> i.grandTotal), totalExpenses, revenue.subtract(totalExpenses),
            products.lowStock(tenantId).size(), series, activity);
    }

    private static <T> BigDecimal sum(List<T> values, Function<T, BigDecimal> amount) {
        return values.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
