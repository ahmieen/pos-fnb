package com.smartfnb.pos.common.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

  /** System clock; injected where time is needed so it can be controlled in tests. */
  @Bean
  public Clock clock() {
    return Clock.systemDefaultZone();
  }
}
