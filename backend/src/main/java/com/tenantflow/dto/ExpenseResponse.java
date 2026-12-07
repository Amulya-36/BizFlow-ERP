package com.tenantflow.dto;

import com.tenantflow.entity.Expense;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseResponse(Long id, String vendorName, String category, BigDecimal amount, BigDecimal gstPaid,
    LocalDate expenseDate, boolean aiExtracted) {
    public static ExpenseResponse from(Expense expense) {
        return new ExpenseResponse(expense.getId(), expense.getVendorName(), expense.getCategory(), expense.getAmount(),
            expense.getGstPaid(), expense.getExpenseDate(), expense.isAiExtracted());
    }
}
