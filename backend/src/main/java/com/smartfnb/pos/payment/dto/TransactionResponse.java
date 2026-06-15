package com.smartfnb.pos.payment.dto;

/** API view of a payment transaction. Nullable cents fields apply to cash only. */
public record TransactionResponse(
    String txnRef,
    Long orderId,
    String status,
    String method,
    long amountDueCents,
    Long amountTenderedCents,
    Long changeReturnedCents,
    String gatewayRef,
    boolean offline) {}
