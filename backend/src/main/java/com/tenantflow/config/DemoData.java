package com.tenantflow.config;

import com.tenantflow.controller.AccountsController;
import com.tenantflow.controller.CustomerController;
import com.tenantflow.controller.ProductController;
import com.tenantflow.dto.CustomerRequest;
import com.tenantflow.dto.ExpenseRequest;
import com.tenantflow.dto.InvoiceLineRequest;
import com.tenantflow.dto.InvoiceRequest;
import com.tenantflow.dto.ProductRequest;
import com.tenantflow.dto.ProductResponse;
import com.tenantflow.dto.StaffRequest;
import com.tenantflow.dto.TenantRegistrationRequest;
import com.tenantflow.entity.Customer;
import com.tenantflow.entity.Role;
import com.tenantflow.repository.CustomerRepository;
import com.tenantflow.repository.InvoiceRepository;
import com.tenantflow.repository.TenantRepository;
import com.tenantflow.repository.UserRepository;
import com.tenantflow.security.TenantContext;
import com.tenantflow.service.ExpenseService;
import com.tenantflow.service.InvoiceService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.demo", havingValue = "true")
@RequiredArgsConstructor
public class DemoData implements ApplicationRunner {
    private static final String COMPANY = "Ramesh Electronics";
    private static final String ADMIN_EMAIL = "admin@demo.com";
    private static final CustomerRequest ANIL = new CustomerRequest("Anil Kumar", "anil.kumar@example.com",
        "+91 90000 12000", null, "Mukarampura, Karimnagar, Telangana 505001");
    private static final CustomerRequest SNEHA = new CustomerRequest("Sneha Reddy", "sneha.reddy@example.com",
        "+91 90000 13000", null, "Kondapur, Hyderabad, Telangana 500084");
    private static final CustomerRequest KARTHIK = new CustomerRequest("Karthik Sharma", "karthik.sharma@example.com",
        "+91 90000 14000", null, "Himayatnagar, Hyderabad, Telangana 500029");

    private final TenantRepository tenants;
    private final UserRepository users;
    private final CustomerRepository customerRecords;
    private final AccountsController accounts;
    private final ProductController products;
    private final CustomerController customers;
    private final InvoiceService invoices;
    private final InvoiceRepository invoiceRecords;
    private final ExpenseService expenses;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void run(ApplicationArguments args) {
        if (tenants.count() != 0) {
            refreshLegacyCustomers();
            return;
        }
        var admin = accounts.register(new TenantRegistrationRequest(COMPANY, "29ABCDE1234F1Z5",
            "24 MG Road, Bengaluru, Karnataka", "+91 98765 43210", "Ramesh Kumar", ADMIN_EMAIL, "Admin@123"));
        var identity = new TenantContext.Identity(admin.tenantId(), admin.userId(), admin.userName(), admin.role());
        TenantContext.set(identity);
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
            identity, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        try {
            accounts.createStaff(new StaffRequest("Meera Shah", "staff@demo.com", "Staff@123", Role.STAFF));
            var headphones = product("ELE-001", "Wireless Headphones", "2499", 32, 8);
            var hubs = product("ELE-002", "USB-C Hub", "1499", 24, 5);
            var keyboards = product("ELE-003", "Mechanical Keyboard", "3299", 4, 5);
            product("ELE-004", "HDMI Cable 2m", "399", 3, 10);
            product("ELE-005", "65W USB-C Charger", "1999", 18, 6);
            var first = customers.create(ANIL);
            var second = customers.create(SNEHA);
            customers.create(KARTHIK);
            for (int offset = 5; offset >= 0; offset--) {
                var invoice = invoices.create(new InvoiceRequest(first.id(),
                    List.of(new InvoiceLineRequest(headphones.id(), 2 + offset % 3),
                        new InvoiceLineRequest(hubs.id(), 1 + offset % 2))));
                invoices.pay(invoice.id());
                LocalDate date = LocalDate.now(ZoneId.of("Asia/Kolkata")).minusMonths(offset);
                invoiceRecords.findByIdAndTenantId(invoice.id(), admin.tenantId()).orElseThrow().setIssuedDate(date);
                expenses.save(new ExpenseRequest("Metro Logistics", "Transport",
                    BigDecimal.valueOf(1700 + offset * 145L), BigDecimal.valueOf(240), date), false);
            }
            invoices.create(new InvoiceRequest(second.id(), List.of(new InvoiceLineRequest(keyboards.id(), 1))));
        } finally {
            TenantContext.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private void refreshLegacyCustomers() {
        var demo = users.findByEmail(ADMIN_EMAIL)
            .filter(user -> COMPANY.equals(user.getTenant().getCompanyName()));
        if (demo.isEmpty()) return;

        var tenant = tenants.lock(demo.get().getTenant().getId()).orElseThrow();
        var existing = customerRecords.findAllByTenantIdOrderByName(tenant.getId());
        boolean migrated = false;
        boolean hasKarthik = false;
        for (Customer customer : existing) {
            if ("Orion Retail".equals(customer.getName()) && "billing@orion.example".equals(customer.getEmail())) {
                applyCustomerDetails(customer, ANIL);
                migrated = true;
            } else if ("Kavya Enterprises".equals(customer.getName()) && "accounts@kavya.example".equals(customer.getEmail())) {
                applyCustomerDetails(customer, SNEHA);
                migrated = true;
            }
            hasKarthik |= KARTHIK.email().equals(customer.getEmail()) || KARTHIK.name().equals(customer.getName());
        }
        if (migrated && !hasKarthik) {
            Customer customer = new Customer();
            customer.setTenant(tenant);
            applyCustomerDetails(customer, KARTHIK);
            customerRecords.save(customer);
        }
    }

    private void applyCustomerDetails(Customer customer, CustomerRequest details) {
        customer.setName(details.name());
        customer.setEmail(details.email());
        customer.setPhone(details.phone());
        customer.setGstNumber(details.gstNumber());
        customer.setBillingAddress(details.billingAddress());
    }

    private ProductResponse product(String sku, String name, String price, int stock, int threshold) {
        return products.create(new ProductRequest(sku, name, new BigDecimal(price), BigDecimal.valueOf(18), stock, threshold));
    }
}
