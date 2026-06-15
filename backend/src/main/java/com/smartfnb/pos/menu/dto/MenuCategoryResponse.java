package com.smartfnb.pos.menu.dto;

import java.util.List;

/** API view of a category together with its items. */
public record MenuCategoryResponse(
    Long id, String name, int displayOrder, boolean active, List<MenuItemResponse> items) {}
