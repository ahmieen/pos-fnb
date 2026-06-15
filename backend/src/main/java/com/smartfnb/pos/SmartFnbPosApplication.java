package com.smartfnb.pos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Entry point for the Smart F&B POS backend. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class SmartFnbPosApplication {

  public static void main(String[] args) {
    SpringApplication.run(SmartFnbPosApplication.class, args);
  }
}
