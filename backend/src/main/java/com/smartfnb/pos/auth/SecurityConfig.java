package com.smartfnb.pos.auth;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Stateless JWT security with role-based access (PRD §6, deny-by-default for the API).
 *
 * <p>Public: SPA + static assets, {@code POST /api/v1/auth/login}, health, Swagger, and
 * {@code GET /api/v1/menu} (customer browsing). Everything else under {@code /api/**} requires
 * authentication, with method-specific role rules.
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

  private final JwtAuthenticationFilter jwtAuthenticationFilter;

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http.csrf(csrf -> csrf.disable())
        .cors(Customizer.withDefaults())
        .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                auth
                    // Static SPA shell + assets
                    .requestMatchers(
                        "/",
                        "/index.html",
                        "/favicon.ico",
                        "/assets/**",
                        "/*.svg",
                        "/*.png",
                        "/*.ico",
                        "/*.webmanifest")
                    .permitAll()
                    // API docs
                    .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**")
                    .permitAll()
                    // Public API
                    .requestMatchers(HttpMethod.POST, "/api/v1/auth/login")
                    .permitAll()
                    .requestMatchers("/api/v1/health", "/actuator/health")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/menu", "/api/v1/menu/**")
                    .permitAll()
                    // Role-gated API
                    .requestMatchers(HttpMethod.POST, "/api/v1/menu/**")
                    .hasRole("ADMIN")
                    .requestMatchers("/api/v1/orders/**")
                    .hasAnyRole("CASHIER", "WAITER", "ADMIN")
                    .requestMatchers("/api/v1/payments/**")
                    .hasAnyRole("CASHIER", "ADMIN")
                    .requestMatchers("/api/**")
                    .authenticated()
                    // SPA client-side routes (/menu, /checkout, /login, ...) and other static
                    .anyRequest()
                    .permitAll())
        .exceptionHandling(
            ex ->
                ex.authenticationEntryPoint(
                        (request, response, authException) ->
                            writeProblem(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized"))
                    .accessDeniedHandler(
                        (request, response, deniedException) ->
                            writeProblem(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden")))
        .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }

  private static void writeProblem(HttpServletResponse response, int status, String title)
      throws java.io.IOException {
    response.setStatus(status);
    response.setContentType("application/problem+json");
    response.getWriter().write("{\"status\":" + status + ",\"title\":\"" + title + "\"}");
  }
}
