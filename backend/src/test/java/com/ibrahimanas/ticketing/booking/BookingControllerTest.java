package com.ibrahimanas.ticketing.booking;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ibrahimanas.ticketing.auth.AuthenticatedUser;
import com.ibrahimanas.ticketing.auth.JwtService;
import com.ibrahimanas.ticketing.auth.Role;
import com.ibrahimanas.ticketing.auth.SecurityConfig;
import com.ibrahimanas.ticketing.booking.dto.BookingResponse;
import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.common.ClockConfig;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(BookingController.class)
@Import({SecurityConfig.class, ClockConfig.class})
class BookingControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean BookingService bookingService;
    @MockitoBean JwtService jwtService;

    static RequestPostProcessor asUser() {
        AuthenticatedUser principal = new AuthenticatedUser(1L, "anas@example.com", Role.USER);
        return authentication(new UsernamePasswordAuthenticationToken(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }

    @Test
    void bookReturns201WithBooking() throws Exception {
        when(bookingService.book(eq(1L), eq(2L), eq(2))).thenReturn(new BookingResponse(5L, 2L,
                "CONF-1", "Java Conf", "Mumbai Hall", Instant.parse("2026-12-20T10:00:00Z"),
                2, new BigDecimal("998.00"), Instant.parse("2026-12-12T12:00:00Z"),
                BookingStatus.CONFIRMED));
        mvc.perform(post("/api/events/2/book").with(asUser())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tickets\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPrice").value(998.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    /** Every non-positive-integer ticket count must be a 400, never coerced. */
    @ParameterizedTest
    @ValueSource(strings = {
            "{\"tickets\":0}", "{\"tickets\":-1}", "{\"tickets\":1.5}",
            "{\"tickets\":\"2\"}", "{\"tickets\":null}", "{}",
            "{\"tickets\":true}"})
    void invalidTicketCountsReturn400(String body) throws Exception {
        mvc.perform(post("/api/events/2/book").with(asUser())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void insufficientSeatsReturns409() throws Exception {
        when(bookingService.book(eq(1L), eq(2L), eq(50)))
                .thenThrow(ApiException.conflict("Not enough seats available"));
        mvc.perform(post("/api/events/2/book").with(asUser())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tickets\":50}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unauthenticatedBookingReturns401() throws Exception {
        mvc.perform(post("/api/events/2/book")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tickets\":1}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredOrTamperedTokenReturns401() throws Exception {
        when(jwtService.parse("bad-token"))
                .thenThrow(ApiException.unauthorized("Invalid or expired token"));
        mvc.perform(post("/api/events/2/book").header("Authorization", "Bearer bad-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tickets\":1}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired token"));
    }
}
