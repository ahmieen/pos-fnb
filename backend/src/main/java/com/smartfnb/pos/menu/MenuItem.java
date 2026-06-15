package com.smartfnb.pos.menu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** A sellable menu item belonging to a {@link MenuCategory} (PRD 1.1 / 3.2 / 4.2). */
@Entity
@Table(name = "menu_items")
public class MenuItem {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "category_id", nullable = false)
  private MenuCategory category;

  @Column(nullable = false, length = 150)
  private String name;

  @Column(length = 500)
  private String description;

  /** Price as fixed-scale decimal (CLAUDE.md §5). Never float/double. */
  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal price;

  @Column(nullable = false, length = 3)
  private String currency;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private Station station;

  @Column(name = "target_prep_minutes", nullable = false)
  private int targetPrepMinutes;

  @Column(nullable = false)
  private boolean available = true;

  protected MenuItem() {
    // for JPA
  }

  public MenuItem(
      MenuCategory category,
      String name,
      String description,
      BigDecimal price,
      String currency,
      Station station,
      int targetPrepMinutes) {
    this.category = category;
    this.name = name;
    this.description = description;
    this.price = price;
    this.currency = currency;
    this.station = station;
    this.targetPrepMinutes = targetPrepMinutes;
    this.available = true;
  }

  public Long getId() {
    return id;
  }

  public MenuCategory getCategory() {
    return category;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public String getCurrency() {
    return currency;
  }

  public Station getStation() {
    return station;
  }

  public int getTargetPrepMinutes() {
    return targetPrepMinutes;
  }

  public boolean isAvailable() {
    return available;
  }
}
