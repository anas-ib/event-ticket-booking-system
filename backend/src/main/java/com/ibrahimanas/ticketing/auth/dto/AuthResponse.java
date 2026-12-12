package com.ibrahimanas.ticketing.auth.dto;

/** Returned after register/login: a Bearer JWT plus the public user view. */
public record AuthResponse(String token, String tokenType, UserResponse user) {
}
