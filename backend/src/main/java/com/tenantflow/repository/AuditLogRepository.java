package com.tenantflow.repository;

import com.tenantflow.entity.AuditLog;
import java.util.List;
import org.springframework.data.repository.Repository;

public interface AuditLogRepository extends Repository<AuditLog, Long> {
    AuditLog save(AuditLog log);
    List<AuditLog> findTop10ByTenantIdOrderByCreatedAtDescIdDesc(long tenantId);
}
