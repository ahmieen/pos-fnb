package com.smartfnb.pos.payment.gateway;

/** Outcome of a gateway charge attempt. */
public record GatewayResult(boolean approved, String gatewayRef, String message) {}
