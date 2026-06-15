package com.smartfnb.pos.payment;

import com.smartfnb.pos.common.Money;
import com.smartfnb.pos.common.TransactionRef;
import com.smartfnb.pos.common.exception.NotFoundException;
import com.smartfnb.pos.order.Order;
import com.smartfnb.pos.order.OrderRepository;
import com.smartfnb.pos.order.OrderStatus;
import com.smartfnb.pos.payment.dto.PayRequest;
import com.smartfnb.pos.payment.dto.TransactionResponse;
import com.smartfnb.pos.payment.gateway.GatewayResult;
import com.smartfnb.pos.payment.gateway.PaymentGateway;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Payment processing (PRD 1.2 / 4.3). Cash is settled locally with change calculation; card/QR
 * run the {@code PENDING_PAYMENT -> SUCCESS/FAILED} state machine through a {@link PaymentGateway}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

  private final OrderRepository orderRepository;
  private final TransactionRepository transactionRepository;
  private final List<PaymentGateway> gateways;
  private final Clock clock;

  @Transactional
  public TransactionResponse pay(PayRequest request) {
    Order order =
        orderRepository
            .findById(request.orderId())
            .orElseThrow(() -> new NotFoundException("Order " + request.orderId() + " not found"));
    if (order.getStatus() == OrderStatus.PAID) {
      throw new IllegalArgumentException("Order " + order.getId() + " is already paid");
    }

    PaymentMethod method = parseMethod(request.method());
    BigDecimal amountDue = Money.normalize(order.getGrandTotal());
    String txnRef = TransactionRef.generate(clock.instant());

    Transaction txn =
        method == PaymentMethod.CASH
            ? processCash(txnRef, order, amountDue, request.amountTenderedCents())
            : processGateway(txnRef, order, method, amountDue);

    return toResponse(transactionRepository.save(txn));
  }

  private Transaction processCash(
      String txnRef, Order order, BigDecimal amountDue, Long tenderedCents) {
    if (tenderedCents == null) {
      throw new IllegalArgumentException("amountTenderedCents is required for CASH payments");
    }
    BigDecimal tendered = Money.ofCents(tenderedCents);
    if (tendered.compareTo(amountDue) < 0) {
      throw new IllegalArgumentException("Insufficient cash tendered for the amount due");
    }
    BigDecimal change = Money.normalize(tendered.subtract(amountDue));

    Transaction txn =
        new Transaction(txnRef, order.getId(), PaymentStatus.SUCCESS, PaymentMethod.CASH, amountDue);
    txn.recordCash(tendered, change);
    log.info("[CASH DRAWER] OPEN for txn {} (change {} {})", txnRef, change, order.getCurrency());
    order.markPaid();
    return txn;
  }

  private Transaction processGateway(
      String txnRef, Order order, PaymentMethod method, BigDecimal amountDue) {
    PaymentGateway gateway =
        gateways.stream()
            .filter(candidate -> candidate.supports(method))
            .findFirst()
            .orElseThrow(
                () -> new IllegalArgumentException("No gateway supports payment method " + method));

    Transaction txn =
        new Transaction(txnRef, order.getId(), PaymentStatus.PENDING_PAYMENT, method, amountDue);
    GatewayResult result = gateway.charge(txnRef, amountDue, order.getCurrency());
    if (result.approved()) {
      txn.markSuccess(result.gatewayRef());
      order.markPaid();
    } else {
      txn.markFailed();
      log.warn("Gateway declined txn {}: {}", txnRef, result.message());
    }
    return txn;
  }

  private static PaymentMethod parseMethod(String raw) {
    try {
      return PaymentMethod.valueOf(raw.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException ex) {
      throw new IllegalArgumentException(
          "Invalid payment method '" + raw + "'. Allowed: CASH, CARD, QR");
    }
  }

  private static TransactionResponse toResponse(Transaction txn) {
    return new TransactionResponse(
        txn.getTxnRef(),
        txn.getOrderId(),
        txn.getStatus().name(),
        txn.getPaymentMethod().name(),
        Money.toCents(txn.getAmountDue()),
        txn.getAmountTendered() != null ? Money.toCents(txn.getAmountTendered()) : null,
        txn.getChangeReturned() != null ? Money.toCents(txn.getChangeReturned()) : null,
        txn.getGatewayRef(),
        txn.isOffline());
  }
}
