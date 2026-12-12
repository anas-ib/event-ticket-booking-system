package com.ibrahimanas.ticketing.auth;

import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.common.ErrorResponses;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates requests carrying {@code Authorization: Bearer <jwt>}.
 * A present-but-invalid token is rejected with 401 immediately; a missing token is left
 * to the security rules (public endpoints still work, protected ones return 401).
 * Auth endpoints are skipped so an expired token never blocks logging in again.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final Clock clock;

    public JwtAuthenticationFilter(JwtService jwt, Clock clock) {
        this.jwt = jwt;
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/api/auth/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }
        try {
            AuthenticatedUser user = jwt.parse(header.substring("Bearer ".length()).trim());
            var authentication = new UsernamePasswordAuthenticationToken(user, null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name())));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            chain.doFilter(request, response);
        } catch (ApiException e) {
            SecurityContextHolder.clearContext();
            ErrorResponses.write(response, clock, HttpStatus.UNAUTHORIZED,
                    e.getMessage(), request.getRequestURI());
        }
    }
}
