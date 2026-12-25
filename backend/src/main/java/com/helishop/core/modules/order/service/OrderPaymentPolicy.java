package com.helishop.core.modules.order.service;

import com.helishop.core.common.constants.*;
import com.helishop.core.modules.order.entity.Order;
import java.time.*;

public final class OrderPaymentPolicy {
    private OrderPaymentPolicy() {}

    // Existing payment_expires_at rows are local VNPAY wall times, even on a UTC JVM.
    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE).withNano(0);
    }

    public static LocalDateTime deadline(PaymentMethod method) {
        return method == PaymentMethod.VNPAY ? now().plusMinutes(15) : null;
    }

    public static OffsetDateTime expiresAt(Order order) {
        var expiry = order.getPaymentExpiresAt();
        return expiry == null ? null : expiry.atZone(ZONE).toOffsetDateTime();
    }

    public static boolean expired(Order order) {
        return order.getPaymentExpiresAt() != null && !order.getPaymentExpiresAt().isAfter(now());
    }

    public static boolean cancellablePayment(Order order) {
        return order.getPaymentStatus() == PaymentStatus.UNPAID || order.getPaymentStatus() == PaymentStatus.FAILED
                || (order.getPaymentStatus() == PaymentStatus.PENDING && expired(order));
    }

    public static boolean open(Order order) {
        return order.getOrderStatus() == OrderStatus.PENDING || order.getOrderStatus() == OrderStatus.CONFIRMED;
    }

    public static boolean canCancel(Order order) {
        return open(order) && cancellablePayment(order);
    }

    public static boolean canPay(Order order) {
        return open(order) && order.getPaymentMethod() == PaymentMethod.VNPAY && !expired(order)
                && (order.getPaymentStatus() == PaymentStatus.UNPAID || order.getPaymentStatus() == PaymentStatus.FAILED);
    }
}
