package com.tenantflow;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Transactional
class AccountsController {
    private final TenantRepository tenants;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final Tokens tokens;
    private final AuditService audit;

    record Registration(@NotBlank @Size(max=150) String companyName, @Size(max=15) String gstNumber,
        @Size(max=255) String address, @Size(max=30) String phone, @NotBlank @Size(max=150) String adminName,
        @NotBlank @Email @Size(max=254) String email, @NotBlank @Size(min=8, max=72) String password) {}
    record Login(@NotBlank @Email @Size(max=254) String email, @NotBlank @Size(max=72) String password) {}
    record StaffInput(@NotBlank @Size(max=150) String name, @NotBlank @Email @Size(max=254) String email,
        @NotBlank @Size(min=8, max=72) String password, @NotNull Role role) {}
    record StaffView(Long id, String name, String email, Role role, boolean active) {
        static StaffView from(User user) { return new StaffView(user.id, user.name, user.email, user.role, user.active); }
    }
    record Profile(String token, Long userId, Long tenantId, String email, String userName, String companyName, Role role) {}

    @io.swagger.v3.oas.annotations.Operation(security = {})
    @PostMapping("/auth/register-tenant")
    @ResponseStatus(HttpStatus.CREATED)
    public Profile register(@Valid @RequestBody Registration input) {
        Tenant tenant = new Tenant();
        tenant.companyName = input.companyName();
        tenant.gstNumber = input.gstNumber();
        tenant.address = input.address();
        tenant.phone = input.phone();
        tenants.save(tenant);
        User admin = addUser(tenant, new StaffInput(input.adminName(), input.email(), input.password(), Role.ADMIN));
        audit.record(tenant, admin.name, "Registered " + tenant.companyName);
        return profile(admin);
    }

    @io.swagger.v3.oas.annotations.Operation(security = {})
    @PostMapping("/auth/login")
    @Transactional(readOnly = true)
    public Profile login(@Valid @RequestBody Login input) {
        return users.findByEmail(normalize(input.email()))
            .filter(user -> user.active && byteLength(input.password()) <= 72 && passwords.matches(input.password(), user.passwordHash))
            .map(this::profile).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
    }

    @GetMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<StaffView> staff() {
        return users.findAllByTenantIdOrderByName(TenantContext.getTenantId()).stream().map(StaffView::from).toList();
    }

    @PostMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public StaffView createStaff(@Valid @RequestBody StaffInput input) {
        Tenant tenant = tenants.lock(TenantContext.getTenantId()).orElseThrow(ApiException::missing);
        User user = addUser(tenant, input);
        audit.record(tenant, "Added staff member " + user.name);
        return StaffView.from(user);
    }

    @PatchMapping("/staff/{id}/toggle-status")
    @PreAuthorize("hasRole('ADMIN')")
    public StaffView toggle(@PathVariable long id) {
        long tenantId = TenantContext.getTenantId();
        Tenant tenant = tenants.lock(tenantId).orElseThrow(ApiException::missing);
        User user = users.findByIdAndTenantId(id, tenantId).orElseThrow(ApiException::missing);
        if (user.active && user.role == Role.ADMIN && users.countByTenantIdAndRoleAndActiveTrue(tenantId, Role.ADMIN) <= 1) {
            throw ApiException.invalid("At least one administrator must stay active.");
        }
        user.active = !user.active;
        audit.record(tenant, (user.active ? "Activated " : "Deactivated ") + user.name);
        return StaffView.from(user);
    }

    private User addUser(Tenant tenant, StaffInput input) {
        if (byteLength(input.password()) > 72) {
            throw ApiException.invalid("Password must use 72 UTF-8 bytes or fewer.");
        }
        User user = new User();
        user.tenant = tenant;
        user.name = input.name();
        user.email = normalize(input.email());
        user.passwordHash = passwords.encode(input.password());
        user.role = input.role();
        return users.save(user);
    }

    private Profile profile(User user) {
        return new Profile(tokens.issue(user), user.id, user.tenant.id, user.email, user.name, user.tenant.companyName, user.role);
    }

    private static String normalize(String email) { return email.strip().toLowerCase(Locale.ROOT); }
    private static int byteLength(String password) { return password.getBytes(StandardCharsets.UTF_8).length; }
}
