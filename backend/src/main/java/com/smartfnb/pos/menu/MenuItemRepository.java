package com.smartfnb.pos.menu;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

  /** Fetches items with their category eagerly to avoid N+1 when building the menu. */
  @Query("select i from MenuItem i join fetch i.category order by i.name asc")
  List<MenuItem> findAllWithCategory();
}
