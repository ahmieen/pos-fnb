package com.smartfnb.pos.auth;

/** Application roles (PRD §6). Authorities are exposed to Spring Security as {@code ROLE_<name>}. */
public enum Role {
  ADMIN,
  CASHIER,
  WAITER,
  KITCHEN,
  CUSTOMER
}
