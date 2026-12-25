package com.helishop.core.modules.payment.controller;

import com.helishop.core.common.response.ApiResponse;
import com.helishop.core.modules.payment.dto.CodSettlement;
import com.helishop.core.modules.payment.service.CodSettlementService;
import com.helishop.core.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/cod")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Đối soát COD", description = "Ghi nhận khoản thu COD theo chứng từ thực nhận")
public class CodSettlementController {
    private final CodSettlementService service;
    private final SecurityUtils security;

    @GetMapping
    @Operation(summary = "Danh sách chờ đối soát", description = "Đơn COD đã giao và chưa ghi nhận tiền, 20 đơn mỗi trang")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Danh sách đơn"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Sai số trang"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Chưa đăng nhập"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Cần quyền admin")})
    public ApiResponse<List<CodSettlement>> outstanding(@RequestParam(defaultValue = "1") int page) {
        return ApiResponse.success(service.outstanding(security.getCurrentUserId(null), page));
    }

    @PostMapping("/{code}")
    @Operation(summary = "Ghi nhận đã thu COD", description = "Đối chiếu đủ số tiền và mã chứng từ duy nhất cho từng đơn")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Đã đối soát"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Sai chứng từ hoặc số tiền"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Chưa đăng nhập"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Cần quyền admin"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Không tìm thấy đơn"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Chứng từ trùng hoặc trạng thái đã đổi")})
    public ApiResponse<CodSettlement> confirm(@PathVariable String code, @Valid @RequestBody CodSettlement.Confirmation input) {
        return ApiResponse.success(service.confirm(security.getCurrentUserId(null), code, input), "Đã đối soát COD");
    }
}
