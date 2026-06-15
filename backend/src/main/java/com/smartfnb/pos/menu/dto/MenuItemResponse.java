package com.smartfnb.pos.menu.dto;

/** API view of a menu item. Price is exposed as integer cents to match the client. */
public record MenuItemResponse(
    Long id,
    Long categoryId,
    String categoryName,
    String name,
    String description,
    long priceCents,
    String currency,
    String station,
    int targetPrepMinutes,
    boolean available) {}
