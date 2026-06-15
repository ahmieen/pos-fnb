package com.smartfnb.pos.common;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A named monotonic counter (e.g. {@code order_queue}) mutated under a pessimistic lock. */
@Entity
@Table(name = "counters")
public class Counter {

  @Id
  @Column(length = 50)
  private String name;

  @Column(nullable = false)
  private long value;

  protected Counter() {
    // for JPA
  }

  public String getName() {
    return name;
  }

  public long getValue() {
    return value;
  }

  public void setValue(long value) {
    this.value = value;
  }
}
