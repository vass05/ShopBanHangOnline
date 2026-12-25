package com.helishop.core.modules.order.service;

import com.helishop.core.common.constants.OrderStatus;
import com.helishop.core.common.exception.AppException;
import com.helishop.core.common.exception.ErrorCode;
import com.helishop.core.modules.order.dto.OrderResponse;
import com.helishop.core.modules.order.entity.Order;
import com.helishop.core.modules.order.repository.CheckoutReceiptRepository;
import com.helishop.core.modules.order.repository.OrderRepository;
import com.helishop.core.modules.order.repository.VoucherRepository;
import com.helishop.core.security.ResourceAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Set;

@Service @RequiredArgsConstructor
public class OrderLifecycleService {
    private final OrderRepository orders;
    private final OrderService orderService;
    private final ResourceAccess access;
    private final CheckoutReceiptRepository receipts;
    private final VoucherRepository vouchers;
    private final org.springframework.context.ApplicationEventPublisher events;

    @Transactional
    public OrderResponse update(Long id, OrderStatus target) {
        var order = orders.findByIdWithLock(id)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Đơn hàng không tồn tại"));
        // Recheck permissions and state after acquiring the lock, not only in the controller.
        access.requireOrderStatus(id, target);
        OrderStatus current = order.getOrderStatus();
        if (current == target) return orderService.mapToResponse(order);
        if (Set.of(OrderStatus.PROCESSING, OrderStatus.SHIPPING, OrderStatus.DELIVERED).contains(target)
                && order.getPaymentMethod() == com.helishop.core.common.constants.PaymentMethod.VNPAY
                && order.getPaymentStatus() != com.helishop.core.common.constants.PaymentStatus.PAID) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Đơn VNPAY cần được xác nhận thanh toán trước khi xử lý giao hàng");
        }
        Set<OrderStatus> allowed = switch (current) {
            case PENDING -> Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED);
            case CONFIRMED -> Set.of(OrderStatus.PROCESSING, OrderStatus.SHIPPING, OrderStatus.CANCELLED);
            case PROCESSING -> Set.of(OrderStatus.SHIPPING, OrderStatus.CANCELLED);
            case SHIPPING -> Set.of(OrderStatus.DELIVERED);
            case DELIVERED -> Set.of(OrderStatus.RETURNED);
            case CANCELLED, RETURNED -> Set.of();
        };
        if (!allowed.contains(target)) throw new AppException(ErrorCode.INVALID_REQUEST, "Không được chuyển trạng thái từ " + current + " sang " + target);
        return transition(order, target);
    }

    @Transactional
    public boolean expire(Long id) {
        var order = orders.findByIdWithLock(id).orElse(null);
        if (order == null || order.getPaymentMethod() != com.helishop.core.common.constants.PaymentMethod.VNPAY
                || !OrderPaymentPolicy.expired(order) || !OrderPaymentPolicy.canCancel(order)) return false;
        transition(order, OrderStatus.CANCELLED);
        return true;
    }

    private OrderResponse transition(Order order, OrderStatus target) {
        if (target == OrderStatus.CANCELLED && order.getVoucherReceiptId() != null) {
            // Lock receipt then voucher before inventory, matching checkout's voucher -> SKU order.
            var receipt = receipts.findByIdWithLock(order.getVoucherReceiptId()).orElseThrow();
            int remaining = receipt.getVoucherOrdersRemaining();
            if (remaining <= 0) throw new IllegalStateException("Số đơn dùng voucher không hợp lệ");
            receipt.setVoucherOrdersRemaining(remaining - 1);
            if (remaining == 1) {
                var voucher = vouchers.findByIdWithLock(receipt.getVoucherId()).orElseThrow();
                if (voucher.getUsedCount() <= 0) throw new IllegalStateException("Số lượt voucher không hợp lệ");
                voucher.setUsedCount(voucher.getUsedCount() - 1);
            }
        }
        OrderResponse result = orderService.updateOrderStatus(order.getId(), target);
        if (target == OrderStatus.CANCELLED || target == OrderStatus.RETURNED) {
            events.publishEvent(new com.helishop.core.modules.product.service.ProductStockChanged(order.getItems().stream()
                    .filter(item -> item.getProductSku() != null && item.getProductSku().getProduct() != null)
                    .map(item -> item.getProductSku().getProduct().getId()).collect(java.util.stream.Collectors.toSet())));
        }
        return result;
    }
}
