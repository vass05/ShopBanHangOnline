package com.helishop.core.modules.user.controller;

import com.helishop.core.common.response.ApiResponse;
import com.helishop.core.modules.user.dto.OpenShopRequest;
import com.helishop.core.modules.user.dto.ShopResponse;
import com.helishop.core.modules.user.service.ShopService;
import com.helishop.core.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/shops")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SELLER')")
@Tag(name = "Seller shop onboarding", description = "Mở và xem gian hàng của người bán hiện tại")
public class ShopController {
    private final ShopService shops;
    private final SecurityUtils security;
    private final com.helishop.core.modules.media.service.SellerImages images;

    @PutMapping("/me")
    @Operation(summary = "Cập nhật gian hàng", description = "Gửi revision hiện tại và hồ sơ đầy đủ. Tạm nghỉ vẫn cho xử lý đơn cũ.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Đã lưu"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Thông tin không hợp lệ"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Không được sửa"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Chưa mở shop"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Tên trùng hoặc hồ sơ đã thay đổi")
    })
    public ApiResponse<ShopResponse> update(@Valid @RequestBody com.helishop.core.modules.user.dto.ShopSettings request) {
        return ApiResponse.success(shops.update(security.getCurrentUserId(null), request), "Đã lưu gian hàng");
    }

    @PostMapping(value = "/me/images", consumes = "multipart/form-data")
    @Operation(summary = "Tải ảnh gian hàng và sản phẩm", description = "Ảnh JPEG, PNG tối đa 5 MB. Trả đường dẫn công khai.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Đã lưu ảnh"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Ảnh không hợp lệ"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Chỉ shop đang hoạt động"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "413", description = "Ảnh quá lớn")
    })
    public ApiResponse<String> image(@RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        ShopResponse shop = shops.mine(security.getCurrentUserId(null));
        if (shop == null || shop.getStatus() != com.helishop.core.common.constants.ShopStatus.ACTIVE) {
            throw new com.helishop.core.common.exception.AppException(com.helishop.core.common.exception.ErrorCode.UNAUTHORIZED);
        }
        return ApiResponse.success(images.store(shop.getId(), file), "Đã lưu ảnh");
    }

    @GetMapping("/me")
    @Operation(summary = "Gian hàng của tôi", description = "Lấy shop theo danh tính đăng nhập. Dữ liệu rỗng nếu tài khoản chưa mở shop.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Thông tin shop hoặc dữ liệu rỗng"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Chưa đăng nhập"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Không phải người bán đang hoạt động")
    })
    public ApiResponse<ShopResponse> mine() {
        return ApiResponse.success(shops.mine(security.getCurrentUserId(null)), "Thông tin gian hàng của tôi");
    }

    @PostMapping("/me")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Mở gian hàng", description = "Một người bán có một shop. Máy chủ xác định owner từ token và trạng thái ACTIVE; không nhận ownerId hoặc status từ client.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Đã mở gian hàng"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Tên hoặc mô tả không hợp lệ"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Chưa đăng nhập"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Không phải người bán đang hoạt động"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Tài khoản đã có shop hoặc tên shop bị trùng")
    })
    public ApiResponse<ShopResponse> open(@Valid @RequestBody OpenShopRequest request) {
        return ApiResponse.success(shops.open(security.getCurrentUserId(null), request), "Mở gian hàng thành công");
    }
}
