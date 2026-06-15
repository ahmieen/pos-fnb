package com.smartfnb.pos.payment;

/** Payment lifecycle (PRD 4.3). */
public enum PaymentStatus {
  PENDING_PAYMENT,
  SUCCESS,
  FAILED,
  CANCELLED
}
