package com.tenantflow.controller;

import com.tenantflow.dto.AuthResponse;
import com.tenantflow.dto.LoginRequest;
import com.tenantflow.dto.StaffRequest;
import com.tenantflow.dto.StaffResponse;
import com.tenantflow.dto.TenantRegistrationRequest;
import com.tenantflow.entity.Role;
import com.tenantflow.entity.Tenant;
import com.tenantflow.entity.User;
import com.tenantflow.exception.ApiException;
import com.tenantflow.repository.TenantRepository;
import com.tenantflow.repository.UserRepository;
import com.tenantflow.security.TenantContext;
import com.tenantflow.security.Tokens;
import com.tenantflow.service.AuditService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Transactional
public class AccountsController {
    private final TenantRepository tenants;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final Tokens tokens;
    private final AuditService audit;

    @io.swagger.v3.oas.annotations.Operation(security = {})
    @PostMapping("/auth/register-tenant")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody TenantRegistrationRequest input) {
        Tenant tenant = new Tenant();
        tenant.setCompanyName(input.companyName());
        tenant.setGstNumber(input.gstNumber());
        tenant.setAddress(input.address());
        tenant.setPhone(input.phone());
        tenants.save(tenant);
        User admin = addUser(tenant, new StaffRequest(input.adminName(), input.email(), input.password(), Role.ADMIN));
        audit.record(tenant, admin.getName(), "Registered " + tenant.getCompanyName());
        return profile(admin);
    }

    @io.swagger.v3.oas.annotations.Operation(security = {})
    @PostMapping("/auth/login")
    @Transactional(readOnly = true)
    public AuthResponse login(@Valid @RequestBody LoginRequest input) {
        return users.findByEmail(normalize(input.email()))
            .filter(user -> user.isActive() && byteLength(input.password()) <= 72 && passwords.matches(input.password(), user.getPasswordHash()))
            .map(this::profile).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
    }

    @GetMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<StaffResponse> staff() {
        return users.findAllByTenantIdOrderByName(TenantContext.getTenantId()).stream().map(StaffResponse::from).toList();
    }

    @PostMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse createStaff(@Valid @RequestBody StaffRequest input) {
        Tenant tenant = tenants.lock(TenantContext.getTenantId()).orElseThrow(ApiException::missing);
        User user = addUser(tenant, input);
        audit.record(tenant, "Added staff member " + user.getName());
        return StaffResponse.from(user);
    }

    @PatchMapping("/staff/{id}/toggle-status")
    @PreAuthorize("hasRole('ADMIN')")
    public StaffResponse toggle(@PathVariable long id) {
        long tenantId = TenantContext.getTenantId();
        Tenant tenant = tenants.lock(tenantId).orElseThrow(ApiException::missing);
        User user = users.findByIdAndTenantId(id, tenantId).orElseThrow(ApiException::missing);
        if (user.isActive() && user.getRole() == Role.ADMIN && users.countByTenantIdAndRoleAndActiveTrue(tenantId, Role.ADMIN) <= 1) {
            throw ApiException.invalid("At least one administrator must stay active.");
        }
        user.setActive(!user.isActive());
        audit.record(tenant, (user.isActive() ? "Activated " : "Deactivated ") + user.getName());
        return StaffResponse.from(user);
    }

    private User addUser(Tenant tenant, StaffRequest input) {
        if (byteLength(input.password()) > 72) {
            throw ApiException.invalid("Password must use 72 UTF-8 bytes or fewer.");
        }
        User user = new User();
        user.setTenant(tenant);
        user.setName(input.name());
        user.setEmail(normalize(input.email()));
        user.setPasswordHash(passwords.encode(input.password()));
        user.setRole(input.role());
        return users.save(user);
    }

    private AuthResponse profile(User user) {
        return new AuthResponse(tokens.issue(user), user.getId(), user.getTenant().getId(), user.getEmail(), user.getName(), user.getTenant().getCompanyName(), user.getRole());
    }

    private static String normalize(String email) { return email.strip().toLowerCase(Locale.ROOT); }
    private static int byteLength(String password) { return password.getBytes(StandardCharsets.UTF_8).length; }
}
