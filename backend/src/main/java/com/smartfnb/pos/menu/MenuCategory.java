package com.smartfnb.pos.menu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A menu category that groups menu items (PRD 1.1). */
@Entity
@Table(name = "menu_categories")
public class MenuCategory {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 100)
  private String name;

  @Column(name = "display_order", nullable = false)
  private int displayOrder;

  @Column(nullable = false)
  private boolean active = true;

  protected MenuCategory() {
    // for JPA
  }

  public MenuCategory(String name, int displayOrder) {
    this.name = name;
    this.displayOrder = displayOrder;
    this.active = true;
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public int getDisplayOrder() {
    return displayOrder;
  }

  public boolean isActive() {
    return active;
  }
}
