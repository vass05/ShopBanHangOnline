package com.helishop.core.modules.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Báo cáo theo ngày tạo đơn tại Việt Nam. Các việc cần xử lý tính trên toàn bộ đơn hiện tại.")
public record SalesDashboard(String shopName, LocalDate fromDate, LocalDate toDate,
        long orders, long paidOrders, BigDecimal paidAmount, Map<String, Long> statuses,
        List<Day> daily, List<BestSeller> topProducts, Operations operations, Platform platform) {
    public record Day(LocalDate date, long orders, BigDecimal paidAmount) {}
    public record BestSeller(Long id, String name, String shopName, long quantity) {}
    public record Operations(long pending, long awaitingCod, BigDecimal codAmount,
                             long closedPaid, long lowStock, long activeProducts) {}
    public record Platform(long buyers, long sellers, long shops) {}
}
