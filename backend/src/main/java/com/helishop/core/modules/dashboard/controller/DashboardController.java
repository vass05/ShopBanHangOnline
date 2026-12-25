package com.helishop.core.modules.dashboard.controller;

import com.helishop.core.common.response.ApiResponse;
import com.helishop.core.modules.dashboard.dto.SalesDashboard;
import com.helishop.core.modules.dashboard.service.DashboardService;
import com.helishop.core.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Tổng quan bán hàng của shop hoặc toàn sàn theo tài khoản đăng nhập")
public class DashboardController {
    private final DashboardService service;
    private final SecurityUtils security;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SELLER')")
    @Operation(summary = "Xem tổng quan bán hàng", description = "Chọn 7, 30 hoặc 90 ngày tính đến hôm nay. Tổng thanh toán gồm phí giao và đã trừ ưu đãi, loại đơn hủy và trả. Phạm vi lấy từ cơ sở dữ liệu.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Thông tin tổng quan"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Khoảng ngày không hợp lệ"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Chưa đăng nhập"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Không có quyền"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Chưa mở gian hàng")
    })
    public ApiResponse<SalesDashboard> dashboard(@RequestParam(defaultValue = "7") int days) {
        return ApiResponse.success(service.load(security.getCurrentUserId(null), days), "Đã tải báo cáo");
    }
}
