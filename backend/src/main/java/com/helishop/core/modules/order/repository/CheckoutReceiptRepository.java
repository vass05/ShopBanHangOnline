package com.helishop.core.modules.order.repository;

import com.helishop.core.modules.order.entity.CheckoutReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CheckoutReceiptRepository extends JpaRepository<CheckoutReceipt, Long> {
    Optional<CheckoutReceipt> findByCustomerIdAndRequestKey(Long customerId, String requestKey);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select r from CheckoutReceipt r where r.id = :id")
    Optional<CheckoutReceipt> findByIdWithLock(@org.springframework.data.repository.query.Param("id") Long id);
}
