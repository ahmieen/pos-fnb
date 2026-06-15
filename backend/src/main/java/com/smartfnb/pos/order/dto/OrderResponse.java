package com.smartfnb.pos.order.dto;

import java.util.List;

public record OrderResponse(
    Long id,
    int queueNumber,
    String status,
    String currency,
    long subtotalCents,
    long serviceChargeCents,
    long taxAmountCents,
    long grandTotalCents,
    List<OrderItemResponse> items) {}
