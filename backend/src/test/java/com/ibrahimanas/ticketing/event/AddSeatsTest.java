package com.ibrahimanas.ticketing.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ibrahimanas.ticketing.auth.JwtService;
import com.ibrahimanas.ticketing.auth.SecurityConfig;
import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.common.ClockConfig;
import com.ibrahimanas.ticketing.event.dto.EventResponse;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@ExtendWith(MockitoExtension.class)
class AddSeatsServiceTest {
    @Mock EventRepository events;

    @Test
    void addSeatsIncrementsAvailableSeats() {
        EventService service = new EventService(events, org.mockito.Mockito.mock(com.ibrahimanas.ticketing.booking.BookingRepository.class),
                Clock.fixed(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC));
        Event event = EventServiceTest.event(1L, "CONF-1", Instant.parse("2026-12-20T10:00:00Z"));
        when(events.findById(1L)).thenReturn(Optional.of(event));
        when(events.incrementSeats(1L, 50)).thenReturn(1);
        EventResponse response = service.addSeats(1L, 50);
        verify(events).incrementSeats(1L, 50);
        assertThat(response.seatsAvailable()).isEqualTo(150);
    }

    @Test
    void addSeatsMissingEventReturns404() {
        EventService service = new EventService(events, org.mockito.Mockito.mock(com.ibrahimanas.ticketing.booking.BookingRepository.class), Clock.systemUTC());
        when(events.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.addSeats(99L, 10))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}

@WebMvcTest(EventController.class)
@Import({SecurityConfig.class, ClockConfig.class})
class AddSeatsControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean EventService eventService;
    @MockitoBean JwtService jwtService;

    @Test
    void adminCanAddSeats() throws Exception {
        when(eventService.addSeats(1L, 50)).thenReturn(new EventResponse(1L, "CONF-1", "Java Conf",
                "Mumbai Hall", "conference", Instant.parse("2026-12-20T10:00:00Z"),
                new BigDecimal("499.00"), 150));
        mvc.perform(post("/api/events/1/add-seats").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"seats\":50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatsAvailable").value(150));
    }

    @Test
    void nonAdminCannotAddSeats() throws Exception {
        mvc.perform(post("/api/events/1/add-seats").with(user("anas").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"seats\":50}"))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"seats\":0}", "{\"seats\":-5}", "{\"seats\":1.5}",
            "{\"seats\":\"50\"}", "{\"seats\":null}", "{}"})
    void invalidSeatCountsReturn400(String body) throws Exception {
        mvc.perform(post("/api/events/1/add-seats").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }
}
