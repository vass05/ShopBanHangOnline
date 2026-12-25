package com.helishop.core.modules.product.repository;

import com.helishop.core.modules.product.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    Page<StockMovement> findByShopIdOrderByIdDesc(Long shopId, Pageable pageable);

    // Called inside the stock transaction. Rollback also discards the movement.
    default void record(ProductSku sku, int delta, String reason, String orderCode) {
        if (delta == 0) return;
        var product = sku.getProduct();
        save(StockMovement.builder().shopId(product.getShop().getId()).productId(product.getId())
                .skuId(sku.getId()).skuCode(sku.getSkuCode()).delta(delta).balance(sku.getStockQuantity())
                .reason(reason).orderCode(orderCode).build());
    }
}
