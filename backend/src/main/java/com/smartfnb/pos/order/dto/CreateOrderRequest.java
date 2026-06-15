package com.smartfnb.pos.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

/** Request to create an order from a list of menu items and quantities. */
public record CreateOrderRequest(@NotEmpty @Valid List<Line> items) {

  public record Line(@NotNull Long menuItemId, @NotNull @Positive Integer quantity) {}
}
