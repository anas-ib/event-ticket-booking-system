package com.ibrahimanas.ticketing.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

/** Writes the consistent JSON error body from servlet-level code (filters, security). */
public final class ErrorResponses {
    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

    private ErrorResponses() {
    }

    public static void write(HttpServletResponse response, Clock clock, HttpStatus status,
                             String message, String path) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        MAPPER.writeValue(response.getWriter(), new ErrorResponse(Instant.now(clock),
                status.value(), status.getReasonPhrase(), message, path, null));
    }
}
