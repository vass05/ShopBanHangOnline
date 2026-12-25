package com.helishop.core.modules.user.controller;

import com.helishop.core.common.response.ApiResponse;
import com.helishop.core.modules.user.dto.Storefront;
import com.helishop.core.modules.user.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/storefronts")
@Tag(name = "Gian hàng", description = "Thông tin công khai của cửa hàng")
public class StorefrontController {
    private final ShopService shops;

    @GetMapping("/{id}")
    @Operation(summary = "Xem gian hàng", description = "Chỉ hiển thị hồ sơ công khai, không gồm địa chỉ kho")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Thông tin cửa hàng"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Gian hàng không hoạt động")
    })
    public ApiResponse<Storefront> get(@PathVariable Long id) {
        return ApiResponse.success(shops.storefront(id));
    }
}
