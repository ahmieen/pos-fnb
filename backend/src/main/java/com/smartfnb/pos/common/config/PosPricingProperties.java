package com.smartfnb.pos.common.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Pricing rules applied server-side when computing order totals (PRD 1.1).
 * Defaults are placeholders to confirm with the business (see application.yml).
 */
@ConfigurationProperties(prefix = "pos.pricing")
public record PosPricingProperties(
    @DefaultValue("0.10") BigDecimal serviceChargeRate,
    @DefaultValue("0.06") BigDecimal taxRate,
    @DefaultValue("MYR") String currency) {}
