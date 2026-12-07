package com.tenantflow;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.demo", havingValue = "true")
@RequiredArgsConstructor
class DemoData implements ApplicationRunner {
    private final TenantRepository tenants;
    private final AccountsController accounts;
    private final ProductController products;
    private final CustomerController customers;
    private final InvoiceService invoices;
    private final InvoiceRepository invoiceRecords;
    private final Expenses expenses;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (tenants.count() != 0) return;
        var admin = accounts.register(new AccountsController.Registration("Ramesh Electronics", "29ABCDE1234F1Z5",
            "24 MG Road, Bengaluru, Karnataka", "+91 98765 43210", "Ramesh Kumar", "admin@demo.com", "Admin@123"));
        var identity = new TenantContext.Identity(admin.tenantId(), admin.userId(), admin.userName(), admin.role());
        TenantContext.set(identity);
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
            identity, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        try {
            accounts.createStaff(new AccountsController.StaffInput("Meera Shah", "staff@demo.com", "Staff@123", Role.STAFF));
            var headphones = product("ELE-001", "Wireless Headphones", "2499", 32, 8);
            var hubs = product("ELE-002", "USB-C Hub", "1499", 24, 5);
            var keyboards = product("ELE-003", "Mechanical Keyboard", "3299", 4, 5);
            product("ELE-004", "HDMI Cable 2m", "399", 3, 10);
            product("ELE-005", "65W USB-C Charger", "1999", 18, 6);
            var first = customers.create(new CustomerController.Input("Orion Retail", "billing@orion.example",
                "+91 90000 12000", "29ABCDE1234F1Z2", "Indiranagar, Bengaluru"));
            var second = customers.create(new CustomerController.Input("Kavya Enterprises", "accounts@kavya.example",
                "+91 90000 13000", "29ABCDE1234F1Z3", "Hosur Road, Bengaluru"));
            for (int offset = 5; offset >= 0; offset--) {
                var invoice = invoices.create(new InvoiceService.Request(first.id(),
                    List.of(new InvoiceService.Line(headphones.id(), 2 + offset % 3),
                        new InvoiceService.Line(hubs.id(), 1 + offset % 2))));
                invoices.pay(invoice.id());
                LocalDate date = LocalDate.now(ZoneId.of("Asia/Kolkata")).minusMonths(offset);
                invoiceRecords.findByIdAndTenantId(invoice.id(), admin.tenantId()).orElseThrow().issuedDate = date;
                expenses.save(new ExpenseController.Input("Metro Logistics", "Transport",
                    BigDecimal.valueOf(1700 + offset * 145L), BigDecimal.valueOf(240), date), false);
            }
            invoices.create(new InvoiceService.Request(second.id(), List.of(new InvoiceService.Line(keyboards.id(), 1))));
        } finally {
            TenantContext.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private ProductController.View product(String sku, String name, String price, int stock, int threshold) {
        return products.create(new ProductController.Input(sku, name, new BigDecimal(price), BigDecimal.valueOf(18), stock, threshold));
    }
}
