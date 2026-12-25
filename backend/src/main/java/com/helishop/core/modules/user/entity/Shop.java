package com.helishop.core.modules.user.entity;

import com.helishop.core.common.base.BaseEntity;
import com.helishop.core.common.constants.ShopStatus;
import com.helishop.core.modules.product.entity.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "shops",
    indexes = {
        @Index(name = "idx_shop_owner_id", columnList = "owner_id"),
        @Index(name = "idx_shop_name", columnList = "shop_name")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Shop extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false, unique = true)
    private User owner;

    @Column(name = "shop_name", nullable = false, unique = true, length = 150)
    private String shopName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "banner_url", length = 500)
    private String bannerUrl;

    @Column(name = "pickup_address", length = 500)
    private String pickupAddress;
    @Column(name = "return_address", length = 500)
    private String returnAddress;
    @Column(name = "paused", nullable = false, columnDefinition = "boolean default false")
    private boolean paused;
    @Column(name = "profile_revision", nullable = false, columnDefinition = "bigint default 0")
    private long revision;

    @Column(name = "rating", precision = 3, scale = 2)
    private BigDecimal rating;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ShopStatus status;

    @Builder.Default
    @OneToMany(mappedBy = "shop", fetch = FetchType.LAZY)
    private List<Product> products = new ArrayList<>();
}
