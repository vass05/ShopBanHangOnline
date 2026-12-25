package com.helishop.core.modules.user.dto;

import jakarta.validation.constraints.*;

public record ShopSettings(@NotBlank @Size(max = 150) String shopName,
        @Size(max = 2000) String description, @Size(max = 500) String logoUrl,
        @Size(max = 500) String bannerUrl, @Size(max = 500) String pickupAddress,
        @Size(max = 500) String returnAddress, @NotNull Boolean paused, @NotNull @PositiveOrZero Long revision) {}
