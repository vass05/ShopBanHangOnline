package com.helishop.core.modules.payment.service;

import com.helishop.core.common.constants.*;
import com.helishop.core.common.exception.*;
import com.helishop.core.modules.order.entity.*;
import com.helishop.core.modules.order.repository.OrderRepository;
import com.helishop.core.modules.order.service.OrderPaymentPolicy;
import com.helishop.core.modules.payment.dto.CodSettlement;
import com.helishop.core.modules.payment.repository.PaymentTransactionRepository;
import com.helishop.core.modules.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CodSettlementService {
    private final UserRepository users;
    private final OrderRepository orders;
    private final PaymentTransactionRepository transactions;

    private void requireAdmin(Long actor) {
        users.findById(actor).filter(u -> u.getRole() == UserRole.ROLE_ADMIN && u.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED));
    }

    private CodSettlement view(Order order) {
        return new CodSettlement(order.getOrderCode(), order.getShop() == null ? null : order.getShop().getShopName(),
                order.getFinalAmount(), order.getPaymentStatus() == PaymentStatus.PAID);
    }

    @Transactional(readOnly = true)
    public List<CodSettlement> outstanding(Long actor, int page) {
        requireAdmin(actor);
        if (page < 1 || page > 1000000) throw new AppException(ErrorCode.INVALID_REQUEST, "Trang không hợp lệ");
        return orders.findAll((root, query, cb) -> cb.and(
                cb.equal(root.get("paymentMethod"), PaymentMethod.COD),
                cb.equal(root.get("orderStatus"), OrderStatus.DELIVERED),
                cb.equal(root.get("paymentStatus"), PaymentStatus.UNPAID)),
                PageRequest.of(page - 1, 20, Sort.by("id"))).stream().map(this::view).toList();
    }

    @Transactional
    public CodSettlement confirm(Long actor, String code, CodSettlement.Confirmation input) {
        requireAdmin(actor);
        Order order = orders.findByOrderCodeWithLock(code)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn"));
        if (order.getPaymentMethod() != PaymentMethod.COD || order.getOrderStatus() != OrderStatus.DELIVERED
                || order.getFinalAmount().compareTo(input.amount()) != 0) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Cần đơn COD đã giao và số tiền khớp với đơn");
        }
        String reference = "COD-" + input.reference().toUpperCase(java.util.Locale.ROOT);
        var previous = transactions.findByTransactionCode(reference);
        if (previous.isPresent() && previous.get().getOrder().getId().equals(order.getId())
                && order.getPaymentStatus() == PaymentStatus.PAID) return view(order);
        if (previous.isPresent() || order.getPaymentStatus() != PaymentStatus.UNPAID) {
            throw new AppException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT, "Mã đối soát đã dùng hoặc đơn đã thay đổi");
        }
        try {
            transactions.saveAndFlush(PaymentTransaction.builder().order(order).transactionCode(reference)
                    .amount(order.getFinalAmount()).paymentGateway("COD").status(PaymentStatus.PAID)
                    .transactionTime(OrderPaymentPolicy.now()).gatewayResponse("adminId=" + actor).build());
        } catch (org.springframework.dao.DataIntegrityViolationException conflict) {
            throw new AppException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT, "Không thể ghi nhận mã đối soát, vui lòng kiểm tra lại");
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        return view(order);
    }
}
