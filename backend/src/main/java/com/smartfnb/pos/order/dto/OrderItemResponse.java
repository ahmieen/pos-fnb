package com.smartfnb.pos.order.dto;

public record OrderItemResponse(
    Long menuItemId, String itemName, long unitPriceCents, int quantity, long lineTotalCents) {}
