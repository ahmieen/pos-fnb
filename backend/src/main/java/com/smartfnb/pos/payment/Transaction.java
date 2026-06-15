package com.smartfnb.pos.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** A payment transaction against an order (PRD 1.2 / 4.3). */
@Entity
@Table(name = "transactions")
public class Transaction {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "txn_ref", nullable = false, length = 40, unique = true)
  private String txnRef;

  @Column(name = "order_id", nullable = false)
  private Long orderId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private PaymentStatus status;

  @Enumerated(EnumType.STRING)
  @Column(name = "payment_method", nullable = false, length = 20)
  private PaymentMethod paymentMethod;

  @Column(name = "amount_due", nullable = false, precision = 19, scale = 4)
  private BigDecimal amountDue;

  @Column(name = "amount_tendered", precision = 19, scale = 4)
  private BigDecimal amountTendered;

  @Column(name = "change_returned", precision = 19, scale = 4)
  private BigDecimal changeReturned;

  @Column(name = "gateway_ref", length = 100)
  private String gatewayRef;

  @Column(name = "is_offline", nullable = false)
  private boolean offline;

  protected Transaction() {
    // for JPA
  }

  public Transaction(
      String txnRef,
      Long orderId,
      PaymentStatus status,
      PaymentMethod paymentMethod,
      BigDecimal amountDue) {
    this.txnRef = txnRef;
    this.orderId = orderId;
    this.status = status;
    this.paymentMethod = paymentMethod;
    this.amountDue = amountDue;
    this.offline = false;
  }

  public void recordCash(BigDecimal tendered, BigDecimal change) {
    this.amountTendered = tendered;
    this.changeReturned = change;
  }

  public void markSuccess(String gatewayRef) {
    this.status = PaymentStatus.SUCCESS;
    this.gatewayRef = gatewayRef;
  }

  public void markFailed() {
    this.status = PaymentStatus.FAILED;
  }

  public Long getId() {
    return id;
  }

  public String getTxnRef() {
    return txnRef;
  }

  public Long getOrderId() {
    return orderId;
  }

  public PaymentStatus getStatus() {
    return status;
  }

  public PaymentMethod getPaymentMethod() {
    return paymentMethod;
  }

  public BigDecimal getAmountDue() {
    return amountDue;
  }

  public BigDecimal getAmountTendered() {
    return amountTendered;
  }

  public BigDecimal getChangeReturned() {
    return changeReturned;
  }

  public String getGatewayRef() {
    return gatewayRef;
  }

  public boolean isOffline() {
    return offline;
  }
}
