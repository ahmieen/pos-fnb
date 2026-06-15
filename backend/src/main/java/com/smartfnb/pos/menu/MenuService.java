package com.smartfnb.pos.menu;

import com.smartfnb.pos.common.exception.NotFoundException;
import com.smartfnb.pos.menu.dto.CreateMenuCategoryRequest;
import com.smartfnb.pos.menu.dto.CreateMenuItemRequest;
import com.smartfnb.pos.menu.dto.MenuCategoryResponse;
import com.smartfnb.pos.menu.dto.MenuItemResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business logic for browsing and managing the menu (PRD 1.1). */
@Service
@RequiredArgsConstructor
public class MenuService {

  private static final String DEFAULT_CURRENCY = "MYR";
  private static final int DEFAULT_PREP_MINUTES = 10;

  private final MenuCategoryRepository categoryRepository;
  private final MenuItemRepository itemRepository;

  @Transactional(readOnly = true)
  public List<MenuCategoryResponse> getMenu() {
    List<MenuCategory> categories = categoryRepository.findAllByOrderByDisplayOrderAscNameAsc();

    Map<Long, List<MenuItemResponse>> itemsByCategory = new LinkedHashMap<>();
    for (MenuItem item : itemRepository.findAllWithCategory()) {
      itemsByCategory
          .computeIfAbsent(item.getCategory().getId(), key -> new ArrayList<>())
          .add(toItemResponse(item));
    }

    List<MenuCategoryResponse> result = new ArrayList<>(categories.size());
    for (MenuCategory category : categories) {
      result.add(
          new MenuCategoryResponse(
              category.getId(),
              category.getName(),
              category.getDisplayOrder(),
              category.isActive(),
              itemsByCategory.getOrDefault(category.getId(), List.of())));
    }
    return result;
  }

  @Transactional
  public MenuCategoryResponse createCategory(CreateMenuCategoryRequest request) {
    int displayOrder = request.displayOrder() != null ? request.displayOrder() : 0;
    MenuCategory saved = categoryRepository.save(new MenuCategory(request.name().trim(), displayOrder));
    return new MenuCategoryResponse(
        saved.getId(), saved.getName(), saved.getDisplayOrder(), saved.isActive(), List.of());
  }

  @Transactional
  public MenuItemResponse createItem(CreateMenuItemRequest request) {
    MenuCategory category =
        categoryRepository
            .findById(request.categoryId())
            .orElseThrow(
                () ->
                    new NotFoundException(
                        "Menu category " + request.categoryId() + " not found"));

    BigDecimal price =
        BigDecimal.valueOf(request.priceCents()).movePointLeft(2).setScale(4, RoundingMode.HALF_UP);
    String currency =
        request.currency() != null && !request.currency().isBlank()
            ? request.currency().trim().toUpperCase(Locale.ROOT)
            : DEFAULT_CURRENCY;
    Station station = parseStation(request.station());
    int prepMinutes =
        request.targetPrepMinutes() != null ? request.targetPrepMinutes() : DEFAULT_PREP_MINUTES;

    MenuItem saved =
        itemRepository.save(
            new MenuItem(
                category,
                request.name().trim(),
                request.description(),
                price,
                currency,
                station,
                prepMinutes));
    return toItemResponse(saved);
  }

  private static Station parseStation(String raw) {
    if (raw == null || raw.isBlank()) {
      return Station.KITCHEN;
    }
    try {
      return Station.valueOf(raw.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException ex) {
      throw new IllegalArgumentException(
          "Invalid station '" + raw + "'. Allowed: BAR, COLD, GRILL, KITCHEN");
    }
  }

  private static MenuItemResponse toItemResponse(MenuItem item) {
    long priceCents =
        item.getPrice().movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    return new MenuItemResponse(
        item.getId(),
        item.getCategory().getId(),
        item.getCategory().getName(),
        item.getName(),
        item.getDescription(),
        priceCents,
        item.getCurrency(),
        item.getStation().name(),
        item.getTargetPrepMinutes(),
        item.isAvailable());
  }
}
