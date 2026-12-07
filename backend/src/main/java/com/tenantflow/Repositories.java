package com.tenantflow;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.*;

interface TenantRepository extends Repository<Tenant, Long> {
    Tenant save(Tenant tenant);
    long count();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tenant t where t.id = :id")
    Optional<Tenant> lock(@Param("id") long id);
}

interface UserRepository extends Repository<User, Long> {
    User save(User user);
    Optional<User> findByEmail(String email);
    Optional<User> findByIdAndTenantIdAndActiveTrue(long id, long tenantId);
    Optional<User> findByIdAndTenantId(long id, long tenantId);
    List<User> findAllByTenantIdOrderByName(long tenantId);
    long countByTenantIdAndRoleAndActiveTrue(long tenantId, Role role);
}

interface ProductRepository extends Repository<Product, Long> {
    Product save(Product product);
    void delete(Product product);
    List<Product> findAllByTenantIdOrderByName(long tenantId);
    @Query("select p from Product p where p.tenant.id = :tenantId and p.stockQuantity <= p.lowStockThreshold order by p.stockQuantity, p.name")
    List<Product> lowStock(@Param("tenantId") long tenantId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findByIdAndTenantId(long id, long tenantId);
}

interface CustomerRepository extends Repository<Customer, Long> {
    Customer save(Customer customer);
    void delete(Customer customer);
    List<Customer> findAllByTenantIdOrderByName(long tenantId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Customer> findByIdAndTenantId(long id, long tenantId);
}

interface InvoiceRepository extends Repository<Invoice, Long> {
    Invoice save(Invoice invoice);
    @EntityGraph(attributePaths = {"customer", "items"})
    List<Invoice> findAllByTenantIdOrderByIdDesc(long tenantId);
    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<Invoice> findByIdAndTenantId(long id, long tenantId);
    @Query("select coalesce(max(i.sequenceNumber), 0) from Invoice i where i.tenant.id = :tenantId")
    long lastSequence(@Param("tenantId") long tenantId);
}

interface ExpenseRepository extends Repository<Expense, Long> {
    Expense save(Expense expense);
    List<Expense> findAllByTenantIdOrderByExpenseDateDescIdDesc(long tenantId);
}

interface AuditRepository extends Repository<AuditLog, Long> {
    AuditLog save(AuditLog log);
    List<AuditLog> findTop10ByTenantIdOrderByCreatedAtDescIdDesc(long tenantId);
}
