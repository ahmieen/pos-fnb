package com.smartfnb.pos.payment.gateway;

import com.smartfnb.pos.payment.PaymentMethod;
import java.math.BigDecimal;

/**
 * Abstraction over an external card/QR payment provider. A real provider (Stripe, Adyen,
 * DuitNow, ...) implements this; for now {@link MockPaymentGateway} simulates approval.
 */
public interface PaymentGateway {

  boolean supports(PaymentMethod method);

  GatewayResult charge(String txnRef, BigDecimal amount, String currency);
}
