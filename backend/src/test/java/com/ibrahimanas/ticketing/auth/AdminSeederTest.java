package com.ibrahimanas.ticketing.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminSeederTest {
    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void seedsAdminWhenConfiguredAndMissing() throws Exception {
        when(users.existsByEmailIgnoreCase("admin@example.com")).thenReturn(false);
        when(encoder.encode("Admin@12345")).thenReturn("hashed");
        new AdminSeeder(users, encoder, clock, "Admin@Example.com", "Admin@12345").run(null);
        ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
        verify(users).save(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getRole()).isEqualTo(Role.ADMIN);
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getEmail()).isEqualTo("admin@example.com");
    }

    @Test
    void doesNothingWhenNotConfigured() throws Exception {
        new AdminSeeder(users, encoder, clock, "", "").run(null);
        verify(users, never()).save(any());
    }

    @Test
    void doesNothingWhenAdminAlreadyExists() throws Exception {
        when(users.existsByEmailIgnoreCase("admin@example.com")).thenReturn(true);
        new AdminSeeder(users, encoder, clock, "admin@example.com", "Admin@12345").run(null);
        verify(users, never()).save(any());
    }
}
