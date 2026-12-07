package com.tenantflow;

import org.springframework.stereotype.Service;

@Service
class AuditService {
    private final AuditRepository logs;

    AuditService(AuditRepository logs) { this.logs = logs; }

    void record(Tenant tenant, String userName, String action) {
        AuditLog log = new AuditLog();
        log.tenant = tenant;
        log.userName = userName;
        log.action = action;
        logs.save(log);
    }

    void record(Tenant tenant, String action) {
        record(tenant, TenantContext.identity().name(), action);
    }
}
