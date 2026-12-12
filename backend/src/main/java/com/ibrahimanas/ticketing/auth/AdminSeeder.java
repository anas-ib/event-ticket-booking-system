package com.ibrahimanas.ticketing.auth;

import java.time.Clock;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the first ADMIN from {@code ADMIN_EMAIL}/{@code ADMIN_PASSWORD} on startup.
 * Registration can never create an admin, so this is the only bootstrap path.
 * Does nothing when the variables are unset or the admin already exists.
 */
@Component
public class AdminSeeder implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final String email;
    private final String password;

    public AdminSeeder(UserRepository users, PasswordEncoder encoder, Clock clock,
                       @Value("${app.admin.email:}") String email,
                       @Value("${app.admin.password:}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.clock = clock;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        String normalized = AuthService.normalize(email);
        if (users.existsByEmailIgnoreCase(normalized)) {
            return;
        }
        users.save(new UserAccount("Admin", normalized, encoder.encode(password),
                Role.ADMIN, Instant.now(clock)));
    }
}
