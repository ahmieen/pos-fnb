package com.smartfnb.pos.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Issues and validates HS256 JWTs carrying the username (subject) and role claim. */
@Service
public class JwtService {

  private final SecretKey key;
  private final long expirationMinutes;
  private final Clock clock;

  public JwtService(
      @Value("${pos.security.jwt.secret}") String secret,
      @Value("${pos.security.jwt.expiration-minutes}") long expirationMinutes,
      Clock clock) {
    this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.expirationMinutes = expirationMinutes;
    this.clock = clock;
  }

  public String generate(String username, String role) {
    Instant now = clock.instant();
    return Jwts.builder()
        .subject(username)
        .claim("role", role)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(expirationMinutes, ChronoUnit.MINUTES)))
        .signWith(key)
        .compact();
  }

  /** Parses and verifies a token, returning its claims, or throws if invalid/expired. */
  public Claims parse(String token) {
    return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
  }
}
