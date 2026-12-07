package com.tenantflow.repository;

import com.tenantflow.entity.Role;
import com.tenantflow.entity.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<User, Long> {
    User save(User user);
    Optional<User> findByEmail(String email);
    Optional<User> findByIdAndTenantIdAndActiveTrue(long id, long tenantId);
    Optional<User> findByIdAndTenantId(long id, long tenantId);
    List<User> findAllByTenantIdOrderByName(long tenantId);
    long countByTenantIdAndRoleAndActiveTrue(long tenantId, Role role);
}
