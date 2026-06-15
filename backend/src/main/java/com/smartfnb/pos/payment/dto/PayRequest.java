package com.smartfnb.pos.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Request to pay an order. {@code amountTenderedCents} is required for CASH and ignored
 * for CARD/QR.
 */
public record PayRequest(
    @NotNull Long orderId,
    @NotBlank String method,
    @PositiveOrZero Long amountTenderedCents) {}
