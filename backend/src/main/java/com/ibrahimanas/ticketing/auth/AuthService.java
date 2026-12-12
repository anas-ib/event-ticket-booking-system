package com.ibrahimanas.ticketing.auth;

import com.ibrahimanas.ticketing.auth.dto.AuthResponse;
import com.ibrahimanas.ticketing.auth.dto.LoginRequest;
import com.ibrahimanas.ticketing.auth.dto.RegisterRequest;
import com.ibrahimanas.ticketing.auth.dto.UserResponse;
import com.ibrahimanas.ticketing.common.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registration and login business rules. */
@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Clock clock;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt, Clock clock) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.clock = clock;
    }

    /**
     * Registers a new USER account.
     *
     * @throws ApiException 409 when the email is already registered (case-insensitive)
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("Email is already registered");
        }
        UserAccount user = new UserAccount(request.name().trim(), email,
                encoder.encode(request.password()), Role.USER, Instant.now(clock));
        users.save(user);
        return responseFor(user);
    }

    /**
     * Verifies credentials and returns a token. Unknown email and wrong password produce
     * the same 401 so the API does not reveal which emails exist.
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        UserAccount user = users.findByEmailIgnoreCase(normalize(request.email()))
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password");
        }
        return responseFor(user);
    }

    private AuthResponse responseFor(UserAccount user) {
        return new AuthResponse(jwt.generateToken(user), "Bearer", UserResponse.from(user));
    }

    static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
