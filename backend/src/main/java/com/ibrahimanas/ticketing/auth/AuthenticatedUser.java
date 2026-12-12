package com.ibrahimanas.ticketing.auth;

/** The authenticated principal extracted from a verified JWT. */
public record AuthenticatedUser(Long id, String email, Role role) {
}
