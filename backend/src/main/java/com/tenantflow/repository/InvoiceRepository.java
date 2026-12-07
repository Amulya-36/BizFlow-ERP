package com.tenantflow.repository;

import com.tenantflow.entity.Invoice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.Repository;

public interface InvoiceRepository extends Repository<Invoice, Long> {
    Invoice save(Invoice invoice);
    @EntityGraph(attributePaths = {"customer", "items"})
    List<Invoice> findAllByTenantIdOrderByIdDesc(long tenantId);
    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<Invoice> findByIdAndTenantId(long id, long tenantId);
    @Query("select coalesce(max(i.sequenceNumber), 0) from Invoice i where i.tenant.id = :tenantId")
    long lastSequence(@Param("tenantId") long tenantId);
}
