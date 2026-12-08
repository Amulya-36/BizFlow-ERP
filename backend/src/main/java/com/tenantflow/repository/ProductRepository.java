package com.tenantflow.repository;

import com.tenantflow.entity.Product;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.Repository;

public interface ProductRepository extends Repository<Product, Long> {
    Product save(Product product);
    void delete(Product product);
    List<Product> findAllByTenantIdOrderByName(long tenantId);
    @Query("select p from Product p where p.tenant.id = :tenantId and p.stockQuantity <= p.lowStockThreshold order by p.stockQuantity, p.name")
    List<Product> lowStock(@Param("tenantId") long tenantId);
    @Query(value = "select * from products where id = :id and tenant_id = :tenantId for update", nativeQuery = true)
    Optional<Product> findByIdAndTenantId(@Param("id") long id, @Param("tenantId") long tenantId);
}
