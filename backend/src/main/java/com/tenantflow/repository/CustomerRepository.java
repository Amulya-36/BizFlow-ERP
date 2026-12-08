package com.tenantflow.repository;

import com.tenantflow.entity.Customer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends Repository<Customer, Long> {
    Customer save(Customer customer);
    void delete(Customer customer);
    List<Customer> findAllByTenantIdOrderByName(long tenantId);
    @Query(value = "select * from customers where id = :id and tenant_id = :tenantId for update", nativeQuery = true)
    Optional<Customer> findByIdAndTenantId(@Param("id") long id, @Param("tenantId") long tenantId);
}
