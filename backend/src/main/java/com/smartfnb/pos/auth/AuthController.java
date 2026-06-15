package com.smartfnb.pos.auth;

import com.smartfnb.pos.auth.dto.LoginRequest;
import com.smartfnb.pos.auth.dto.LoginResponse;
import com.smartfnb.pos.auth.dto.MeResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Authentication endpoints (PRD §6). */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;

  @PostMapping("/login")
  public LoginResponse login(@Valid @RequestBody LoginRequest request) {
    User user =
        userRepository
            .findByUsername(request.username())
            .filter(User::isActive)
            .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
    if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
      throw new BadCredentialsException("Invalid username or password");
    }
    String token = jwtService.generate(user.getUsername(), user.getRole().name());
    return new LoginResponse(token, user.getUsername(), user.getRole().name());
  }

  @GetMapping("/me")
  public MeResponse me(Authentication authentication) {
    String role =
        authentication.getAuthorities().stream()
            .findFirst()
            .map(authority -> authority.getAuthority().replaceFirst("^ROLE_", ""))
            .orElse("");
    return new MeResponse(authentication.getName(), role);
  }
}
