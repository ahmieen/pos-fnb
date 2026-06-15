package com.smartfnb.pos.common.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lightweight liveness endpoint consumed by the frontend connection indicator.
 *
 * <p>Returns {@code {"status":"UP"}}. This is intentionally separate from Spring Boot
 * Actuator's {@code /actuator/health} so the public API surface owns its own contract
 * under {@code /api/v1}.
 */
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

  @GetMapping
  public HealthResponse health() {
    return new HealthResponse("UP");
  }

  /** Minimal health payload. */
  public record HealthResponse(String status) {}
}
