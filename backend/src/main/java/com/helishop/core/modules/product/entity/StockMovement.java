package com.helishop.core.modules.product.entity;

import com.helishop.core.common.base.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "stock_movements", indexes = @Index(name = "idx_stock_shop_id", columnList = "shop_id,id"))
@Getter @Builder @NoArgsConstructor @AllArgsConstructor
public class StockMovement extends BaseEntity {
    @Column(name = "shop_id", nullable = false) private Long shopId;
    @Column(nullable = false) private Long productId;
    @Column(nullable = false) private Long skuId;
    @Column(nullable = false) private String skuCode;
    @Column(nullable = false) private Integer delta;
    @Column(nullable = false) private Integer balance;
    @Column(nullable = false) private String reason;
    private String orderCode;
}
