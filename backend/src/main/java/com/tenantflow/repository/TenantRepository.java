package com.tenantflow.repository;

import com.tenantflow.entity.Tenant;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.Repository;

public interface TenantRepository extends Repository<Tenant, Long> {
    Tenant save(Tenant tenant);
    long count();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tenant t where t.id = :id")
    Optional<Tenant> lock(@Param("id") long id);
}
