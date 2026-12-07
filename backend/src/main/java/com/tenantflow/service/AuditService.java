package com.tenantflow.service;

import com.tenantflow.entity.AuditLog;
import com.tenantflow.entity.Tenant;
import com.tenantflow.repository.AuditLogRepository;
import com.tenantflow.security.TenantContext;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditLogRepository logs;

    AuditService(AuditLogRepository logs) { this.logs = logs; }

    public void record(Tenant tenant, String userName, String action) {
        AuditLog log = new AuditLog();
        log.setTenant(tenant);
        log.setUserName(userName);
        log.setAction(action);
        logs.save(log);
    }

    public void record(Tenant tenant, String action) {
        record(tenant, TenantContext.identity().name(), action);
    }
}
