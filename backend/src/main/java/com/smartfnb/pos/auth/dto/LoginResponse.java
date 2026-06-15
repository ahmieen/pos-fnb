package com.smartfnb.pos.auth.dto;

public record LoginResponse(String token, String username, String role) {}
