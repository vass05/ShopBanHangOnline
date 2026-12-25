package com.helishop.core.modules.dashboard.service;

import com.helishop.core.common.constants.*;
import com.helishop.core.common.exception.*;
import com.helishop.core.modules.dashboard.dto.SalesDashboard;
import com.helishop.core.modules.dashboard.dto.SalesDashboard.Day;
import com.helishop.core.modules.dashboard.repository.DashboardRepository;
import com.helishop.core.modules.order.service.OrderPaymentPolicy;
import com.helishop.core.modules.user.entity.Shop;
import com.helishop.core.modules.user.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final UserRepository users;
    private final ShopRepository shops;
    private final DashboardRepository reports;

    @Transactional(readOnly = true)
    public SalesDashboard load(Long userId, int days) {
        if (!Set.of(7,30,90).contains(days)) throw new AppException(ErrorCode.INVALID_REQUEST, "Chọn 7, 30 hoặc 90 ngày");
        var user = users.findById(userId).filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED));
        Shop shop = null;
        if (user.getRole() == UserRole.ROLE_SELLER) {
            shop = shops.findByOwnerId(userId).orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Bạn cần mở gian hàng trước"));
            if (shop.getStatus() != ShopStatus.ACTIVE) throw new AppException(ErrorCode.UNAUTHORIZED);
        } else if (user.getRole() != UserRole.ROLE_ADMIN) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        LocalDate today = LocalDate.now(OrderPaymentPolicy.ZONE);
        LocalDate start = today.minusDays(days - 1);
        var scope = new DashboardRepository.Scope(shop == null ? null : shop.getId(), start, today.plusDays(1));
        Map<LocalDate, Day> series = new LinkedHashMap<>();
        start.datesUntil(scope.endExclusive()).forEach(d -> series.put(d, new Day(d, 0, BigDecimal.ZERO)));
        Map<String, Long> statuses = new LinkedHashMap<>();
        for (var status : OrderStatus.values()) statuses.put(status.name(), 0L);
        long orders = 0, paidOrders = 0;
        BigDecimal amount = BigDecimal.ZERO;
        for (var bucket : reports.buckets(scope)) {
            orders += bucket.orders();
            paidOrders += bucket.paidOrders();
            amount = amount.add(bucket.paidAmount());
            statuses.merge(bucket.status(), bucket.orders(), Long::sum);
            var day = series.get(bucket.date());
            series.put(day.date(), new Day(day.date(), day.orders() + bucket.orders(), day.paidAmount().add(bucket.paidAmount())));
        }
        return new SalesDashboard(shop == null ? null : shop.getShopName(), start, today, orders, paidOrders, amount,
                statuses, List.copyOf(series.values()), reports.topProducts(scope), reports.operations(scope),
                shop == null ? reports.platform() : null);
    }
}
