package com.smartfnb.pos.payment.gateway;

import com.smartfnb.pos.payment.PaymentMethod;
import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * SIMULATED card/QR gateway (sanctioned mock — see MEMORY.md). Approves every charge and
 * returns a synthetic gateway reference. Swap for a real {@link PaymentGateway} implementation
 * to integrate an actual provider without touching the payment service.
 */
@Slf4j
@Component
public class MockPaymentGateway implements PaymentGateway {

  private static final Set<PaymentMethod> SUPPORTED = EnumSet.of(PaymentMethod.CARD, PaymentMethod.QR);

  @Override
  public boolean supports(PaymentMethod method) {
    return SUPPORTED.contains(method);
  }

  @Override
  public GatewayResult charge(String txnRef, BigDecimal amount, String currency) {
    String gatewayRef = "MOCK-" + txnRef;
    log.info("[MOCK GATEWAY] Approving charge {} {} for txn {} -> {}", amount, currency, txnRef, gatewayRef);
    return new GatewayResult(true, gatewayRef, "Approved by simulated gateway");
  }
}
