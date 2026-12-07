package com.tenantflow.repository;

import com.tenantflow.entity.Customer;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;

public interface CustomerRepository extends Repository<Customer, Long> {
    Customer save(Customer customer);
    void delete(Customer customer);
    List<Customer> findAllByTenantIdOrderByName(long tenantId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Customer> findByIdAndTenantId(long id, long tenantId);
}
