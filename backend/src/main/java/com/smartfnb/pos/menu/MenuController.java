package com.smartfnb.pos.menu;

import com.smartfnb.pos.menu.dto.CreateMenuCategoryRequest;
import com.smartfnb.pos.menu.dto.CreateMenuItemRequest;
import com.smartfnb.pos.menu.dto.MenuCategoryResponse;
import com.smartfnb.pos.menu.dto.MenuItemResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** REST endpoints for the menu (PRD 1.1). */
@RestController
@RequestMapping("/api/v1/menu")
@RequiredArgsConstructor
public class MenuController {

  private final MenuService menuService;

  @GetMapping
  public List<MenuCategoryResponse> getMenu() {
    return menuService.getMenu();
  }

  @PostMapping("/categories")
  @ResponseStatus(HttpStatus.CREATED)
  public MenuCategoryResponse createCategory(@Valid @RequestBody CreateMenuCategoryRequest request) {
    return menuService.createCategory(request);
  }

  @PostMapping("/items")
  @ResponseStatus(HttpStatus.CREATED)
  public MenuItemResponse createItem(@Valid @RequestBody CreateMenuItemRequest request) {
    return menuService.createItem(request);
  }
}
