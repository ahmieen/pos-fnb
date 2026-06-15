package com.smartfnb.pos.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateMenuCategoryRequest(
    @NotBlank @Size(max = 100) String name, Integer displayOrder) {}
