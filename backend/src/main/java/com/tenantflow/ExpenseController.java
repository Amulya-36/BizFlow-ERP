package com.tenantflow;

import jakarta.validation.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
class ExpenseController {
    private final Expenses expenses;
    private final ReceiptScanner scanner;
    private final Validator validator;

    record Input(@NotBlank @Size(max=150) String vendorName, @NotBlank @Size(max=80) String category,
        @NotNull @Positive @Digits(integer=12, fraction=2) BigDecimal amount,
        @NotNull @PositiveOrZero @Digits(integer=12, fraction=2) BigDecimal gstPaid, @NotNull LocalDate expenseDate) {}
    record View(Long id, String vendorName, String category, BigDecimal amount, BigDecimal gstPaid,
        LocalDate expenseDate, boolean aiExtracted) {
        static View from(Expense expense) {
            return new View(expense.id, expense.vendorName, expense.category, expense.amount,
                expense.gstPaid, expense.expenseDate, expense.aiExtracted);
        }
    }

    @GetMapping
    List<View> list() { return expenses.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    View create(@Valid @RequestBody Input input) { return expenses.save(input, false); }

    @PostMapping(value = "/scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    View scan(@RequestPart("file") MultipartFile file) {
        Input input = scanner.scan(file);
        if (!validator.validate(input).isEmpty()) {
            throw ApiException.invalid("Some receipt fields could not be read. Enter this expense manually.");
        }
        return expenses.save(input, true);
    }
}

@Service
@RequiredArgsConstructor
@Transactional
class Expenses {
    private final ExpenseRepository expenses;
    private final UserRepository users;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public List<ExpenseController.View> list() {
        return expenses.findAllByTenantIdOrderByExpenseDateDescIdDesc(TenantContext.getTenantId())
            .stream().map(ExpenseController.View::from).toList();
    }

    public ExpenseController.View save(ExpenseController.Input input, boolean extracted) {
        if (input.gstPaid().compareTo(input.amount()) > 0) {
            throw ApiException.invalid("GST paid cannot exceed the total expense.");
        }
        User author = users.findByIdAndTenantIdAndActiveTrue(TenantContext.getUserId(), TenantContext.getTenantId())
            .orElseThrow(ApiException::missing);
        Expense expense = new Expense();
        expense.tenant = author.tenant;
        expense.uploadedBy = author;
        expense.vendorName = input.vendorName();
        expense.category = input.category();
        expense.amount = input.amount();
        expense.gstPaid = input.gstPaid();
        expense.expenseDate = input.expenseDate();
        expense.aiExtracted = extracted;
        expenses.save(expense);
        audit.record(author.tenant, (extracted ? "Scanned receipt from " : "Recorded expense for ") + expense.vendorName);
        return ExpenseController.View.from(expense);
    }
}
