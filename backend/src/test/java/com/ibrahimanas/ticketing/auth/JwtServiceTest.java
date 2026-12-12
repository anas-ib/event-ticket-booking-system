package com.ibrahimanas.ticketing.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ibrahimanas.ticketing.common.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class JwtServiceTest {
    private static final String SECRET = "test-secret-that-is-at-least-32-characters-long";
    private static final Instant NOW = Instant.parse("2026-12-12T12:00:00Z");

    private UserAccount user() {
        UserAccount user = new UserAccount("Ibrahim", "anas@example.com", "hashed", Role.ADMIN, NOW);
        user.setId(42L);
        return user;
    }

    @Test
    void generatedTokenParsesBackToSameUser() {
        JwtService jwt = new JwtService(SECRET, 60_000, Clock.fixed(NOW, ZoneOffset.UTC));
        AuthenticatedUser parsed = jwt.parse(jwt.generateToken(user()));
        assertThat(parsed.id()).isEqualTo(42L);
        assertThat(parsed.email()).isEqualTo("anas@example.com");
        assertThat(parsed.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void expiredTokenIsRejectedWithUnauthorized() {
        JwtService issuer = new JwtService(SECRET, 1_000, Clock.fixed(NOW, ZoneOffset.UTC));
        String token = issuer.generateToken(user());
        JwtService later = new JwtService(SECRET, 1_000,
                Clock.fixed(NOW.plusSeconds(3600), ZoneOffset.UTC));
        assertThatThrownBy(() -> later.parse(token))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void tamperedTokenIsRejectedWithUnauthorized() {
        JwtService jwt = new JwtService(SECRET, 60_000, Clock.fixed(NOW, ZoneOffset.UTC));
        String token = jwt.generateToken(user());
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThatThrownBy(() -> jwt.parse(tampered))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtService issuer = new JwtService(SECRET, 60_000, Clock.fixed(NOW, ZoneOffset.UTC));
        JwtService other = new JwtService("another-secret-that-is-also-32-characters!!", 60_000,
                Clock.fixed(NOW, ZoneOffset.UTC));
        assertThatThrownBy(() -> other.parse(issuer.generateToken(user())))
                .isInstanceOf(ApiException.class);
    }
}
