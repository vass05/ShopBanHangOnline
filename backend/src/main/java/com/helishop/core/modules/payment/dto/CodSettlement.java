package com.helishop.core.modules.payment.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public record CodSettlement(String orderCode, String shopName, BigDecimal amount, boolean settled) {
    public record Confirmation(
            @NotBlank @Pattern(regexp = "[a-zA-Z0-9._/-]{3,80}") String reference,
            @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal amount) {}
}
