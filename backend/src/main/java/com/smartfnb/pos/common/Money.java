package com.smartfnb.pos.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Money helpers (CLAUDE.md §5). Internal amounts are {@link BigDecimal} scale 4, HALF_UP.
 * The API boundary uses integer minor units (cents) to match the client.
 */
public final class Money {

  public static final int SCALE = 4;
  public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

  private Money() {}

  /** Convert integer cents to a scale-4 BigDecimal. */
  public static BigDecimal ofCents(long cents) {
    return BigDecimal.valueOf(cents).movePointLeft(2).setScale(SCALE, ROUNDING);
  }

  /** Convert a monetary BigDecimal to integer cents. */
  public static long toCents(BigDecimal amount) {
    return amount.movePointRight(2).setScale(0, ROUNDING).longValueExact();
  }

  /** Normalize to the canonical scale/rounding. */
  public static BigDecimal normalize(BigDecimal amount) {
    return amount.setScale(SCALE, ROUNDING);
  }
}
