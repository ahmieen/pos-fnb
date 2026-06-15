package com.smartfnb.pos.common;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;

/**
 * Generates a non-sequential, time-sortable transaction reference (PRD 1.2):
 * {@code TXN-<12 hex ms><8 hex random>} — lexicographically ordered by time, unguessable.
 */
public final class TransactionRef {

  private static final SecureRandom RANDOM = new SecureRandom();

  private TransactionRef() {}

  public static String generate(Instant now) {
    String time = String.format("%012x", now.toEpochMilli());
    String rand = String.format("%08x", RANDOM.nextInt());
    return ("TXN-" + time + rand).toUpperCase(Locale.ROOT);
  }
}
