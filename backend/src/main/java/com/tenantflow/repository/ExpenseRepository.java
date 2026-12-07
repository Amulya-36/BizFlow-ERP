package com.tenantflow.repository;

import com.tenantflow.entity.Expense;
import java.util.List;
import org.springframework.data.repository.Repository;

public interface ExpenseRepository extends Repository<Expense, Long> {
    Expense save(Expense expense);
    List<Expense> findAllByTenantIdOrderByExpenseDateDescIdDesc(long tenantId);
}
