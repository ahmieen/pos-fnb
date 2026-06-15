package com.smartfnb.pos.payment;

/** Supported payment methods. CASH is processed locally; CARD/QR go through a gateway. */
public enum PaymentMethod {
  CASH,
  CARD,
  QR
}
