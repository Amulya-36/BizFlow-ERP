package com.tenantflow.service;

import com.tenantflow.dto.ExpenseRequest;
import com.tenantflow.dto.ExpenseResponse;
import com.tenantflow.entity.Expense;
import com.tenantflow.entity.User;
import com.tenantflow.exception.ApiException;
import com.tenantflow.repository.ExpenseRepository;
import com.tenantflow.repository.UserRepository;
import com.tenantflow.security.TenantContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ExpenseService {
    private final ExpenseRepository expenses;
    private final UserRepository users;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public List<ExpenseResponse> list() {
        return expenses.findAllByTenantIdOrderByExpenseDateDescIdDesc(TenantContext.getTenantId())
            .stream().map(ExpenseResponse::from).toList();
    }

    public ExpenseResponse save(ExpenseRequest input, boolean extracted) {
        if (input.gstPaid().compareTo(input.amount()) > 0) {
            throw ApiException.invalid("GST paid cannot exceed the total expense.");
        }
        User author = users.findByIdAndTenantIdAndActiveTrue(TenantContext.getUserId(), TenantContext.getTenantId())
            .orElseThrow(ApiException::missing);
        Expense expense = new Expense();
        expense.setTenant(author.getTenant());
        expense.setUploadedBy(author);
        expense.setVendorName(input.vendorName());
        expense.setCategory(input.category());
        expense.setAmount(input.amount());
        expense.setGstPaid(input.gstPaid());
        expense.setExpenseDate(input.expenseDate());
        expense.setAiExtracted(extracted);
        expenses.save(expense);
        audit.record(author.getTenant(), (extracted ? "Scanned receipt from " : "Recorded expense for ") + expense.getVendorName());
        return ExpenseResponse.from(expense);
    }
}
