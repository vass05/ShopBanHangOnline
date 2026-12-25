package com.helishop.core.modules.order.service;

import com.helishop.core.common.constants.*;
import com.helishop.core.common.exception.*;
import com.helishop.core.modules.product.entity.ProductSku;
import com.helishop.core.modules.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.TreeSet;

final class CheckoutPolicy {
    private CheckoutPolicy() {}

    static BigDecimal shippingFee(PaymentMethod method, String shipping) {
        if (method != PaymentMethod.COD && method != PaymentMethod.VNPAY) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Phương thức thanh toán chưa được hỗ trợ");
        }
        return BigDecimal.valueOf(switch (shipping == null ? "" : shipping) {
            case "standard" -> 30000;
            case "express" -> 50000;
            case "economy" -> 15000;
            default -> throw new AppException(ErrorCode.INVALID_REQUEST, "Phương thức giao hàng không hợp lệ");
        });
    }

    static void requireSellable(Collection<ProductSku> skus, UserRepository users, boolean lock) {
        var sellers = new TreeSet<Long>();
        for (var sku : skus) {
            var product = sku.getProduct();
            if (sku.isPaused() || product == null || product.getStatus() != ProductStatus.ACTIVE || product.getShop() == null
                    || product.getShop().isPaused() || product.getShop().getStatus() != ShopStatus.ACTIVE || product.getShop().getOwner() == null) {
                throw unavailable();
            }
            if (sku.getPrice() == null || sku.getPrice().signum() < 0) {
                throw new AppException(ErrorCode.INVALID_REQUEST, "Giá SKU không hợp lệ");
            }
            sellers.add(product.getShop().getOwner().getId());
        }
        // Serialize checkout with account suspension, in a stable order across shops.
        for (var id : sellers) {
            var seller = (lock ? users.findByIdWithLock(id) : users.findById(id)).orElseThrow(CheckoutPolicy::unavailable);
            if (seller.getStatus() != UserStatus.ACTIVE || seller.getRole() != UserRole.ROLE_SELLER || (lock && users.hasPausedShop(id))) throw unavailable();
        }
    }

    private static AppException unavailable() {
        return new AppException(ErrorCode.INVALID_REQUEST, "Sản phẩm hoặc gian hàng ngừng bán");
    }
}
