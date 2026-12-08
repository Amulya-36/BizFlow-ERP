package com.tenantflow.repository;

import com.tenantflow.entity.Tenant;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.Repository;

public interface TenantRepository extends Repository<Tenant, Long> {
    Tenant save(Tenant tenant);
    long count();
    // Keep the lock within the caller's transaction with TiDB-compatible SQL.
    @Query(value = "select * from tenants where id = :id for update", nativeQuery = true)
    Optional<Tenant> lock(@Param("id") long id);
}
