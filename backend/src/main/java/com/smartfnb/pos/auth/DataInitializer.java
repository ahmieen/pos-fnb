package com.smartfnb.pos.auth;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Seeds the first ADMIN user on an empty database so the system can be logged into. */
@Slf4j
@Component
public class DataInitializer implements CommandLineRunner {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final String adminUsername;
  private final String adminPassword;

  public DataInitializer(
      UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      @Value("${pos.security.bootstrap-admin.username}") String adminUsername,
      @Value("${pos.security.bootstrap-admin.password}") String adminPassword) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.adminUsername = adminUsername;
    this.adminPassword = adminPassword;
  }

  @Override
  public void run(String... args) {
    if (userRepository.count() > 0) {
      return;
    }
    userRepository.save(
        new User(adminUsername, passwordEncoder.encode(adminPassword), Role.ADMIN));
    log.warn(
        "Bootstrapped ADMIN user '{}'. CHANGE THE PASSWORD: set ADMIN_PASSWORD before first run "
            + "or update the user. (Default dev password is in use if you didn't set it.)",
        adminUsername);
  }
}
