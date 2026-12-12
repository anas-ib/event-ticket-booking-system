package com.ibrahimanas.ticketing.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ibrahimanas.ticketing.auth.dto.AuthResponse;
import com.ibrahimanas.ticketing.auth.dto.LoginRequest;
import com.ibrahimanas.ticketing.auth.dto.RegisterRequest;
import com.ibrahimanas.ticketing.common.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-12T12:00:00Z");
    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;
    @Mock JwtService jwt;
    AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, encoder, jwt, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void registerCreatesUserWithHashedPasswordAndNormalizedEmail() {
        when(users.existsByEmailIgnoreCase("anas@example.com")).thenReturn(false);
        when(encoder.encode("password123")).thenReturn("hashed");
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(jwt.generateToken(any())).thenReturn("token-1");

        AuthResponse response = service.register(
                new RegisterRequest("Ibrahim Anas", "  Anas@Example.com ", "password123"));

        ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
        verify(users).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("anas@example.com");
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(captor.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(captor.getValue().getCreatedAt()).isEqualTo(NOW);
        assertThat(response.token()).isEqualTo("token-1");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("anas@example.com");
        assertThat(response.user().role()).isEqualTo(Role.USER);
    }

    @Test
    void registerRejectsDuplicateEmailWithConflict() {
        when(users.existsByEmailIgnoreCase("anas@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.register(
                new RegisterRequest("Ibrahim", "ANAS@example.com", "password123")))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.CONFLICT));
        verify(users, never()).save(any());
    }

    @Test
    void loginReturnsTokenForCorrectCredentials() {
        UserAccount user = new UserAccount("Ibrahim", "anas@example.com", "hashed", Role.ADMIN, NOW);
        when(users.findByEmailIgnoreCase("anas@example.com")).thenReturn(Optional.of(user));
        when(encoder.matches("password123", "hashed")).thenReturn(true);
        when(jwt.generateToken(user)).thenReturn("token-2");

        AuthResponse response = service.login(new LoginRequest("Anas@Example.com", "password123"));

        assertThat(response.token()).isEqualTo("token-2");
        assertThat(response.user().role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void loginRejectsUnknownEmailWithUnauthorized() {
        when(users.findByEmailIgnoreCase(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.login(new LoginRequest("nobody@example.com", "password123")))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void loginRejectsWrongPasswordWithUnauthorized() {
        UserAccount user = new UserAccount("Ibrahim", "anas@example.com", "hashed", Role.USER, NOW);
        when(users.findByEmailIgnoreCase("anas@example.com")).thenReturn(Optional.of(user));
        when(encoder.matches("wrong-password", "hashed")).thenReturn(false);
        assertThatThrownBy(() -> service.login(new LoginRequest("anas@example.com", "wrong-password")))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
