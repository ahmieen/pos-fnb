package com.smartfnb.pos.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateMenuItemRequest(
    @NotNull Long categoryId,
    @NotBlank @Size(max = 150) String name,
    @Size(max = 500) String description,
    @NotNull @PositiveOrZero Long priceCents,
    @Size(max = 3) String currency,
    String station,
    @Positive Integer targetPrepMinutes) {}
