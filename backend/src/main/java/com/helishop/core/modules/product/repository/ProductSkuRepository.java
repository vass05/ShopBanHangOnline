package com.helishop.core.modules.product.repository;

import com.helishop.core.modules.product.entity.ProductSku;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProductSkuRepository extends JpaRepository<ProductSku, Long> {

    @Query("select s from ProductSku s join fetch s.product p where p.shop.id = :shop and s.paused = false and s.stockQuantity <= 5 order by s.stockQuantity,s.id")
    org.springframework.data.domain.Page<ProductSku> lowStock(@Param("shop") Long shop, org.springframework.data.domain.Pageable pageable);

    Optional<ProductSku> findBySkuCode(String skuCode);

    Optional<ProductSku> findBySkuCodeIgnoreCase(String skuCode);

    @Query("SELECT s.id FROM ProductSku s WHERE s.product.id = :productId ORDER BY s.id")
    java.util.List<Long> findIdsByProductId(@Param("productId") Long productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ProductSku s WHERE s.id = :id")
    Optional<ProductSku> findByIdWithLock(@Param("id") Long id);

    @Query("SELECT s FROM ProductSku s JOIN FETCH s.product p JOIN FETCH p.shop sh WHERE s.id = :id")
    Optional<ProductSku> findByIdWithProductAndShop(@Param("id") Long id);
}
