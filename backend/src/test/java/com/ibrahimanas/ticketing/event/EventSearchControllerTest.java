package com.ibrahimanas.ticketing.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ibrahimanas.ticketing.auth.JwtService;
import com.ibrahimanas.ticketing.auth.SecurityConfig;
import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.common.ClockConfig;
import com.ibrahimanas.ticketing.event.dto.EventResponse;
import com.ibrahimanas.ticketing.event.dto.EventSearchCriteria;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Search must be routed to the search handler, never captured by /api/events/{id}. */
@WebMvcTest(EventController.class)
@Import({SecurityConfig.class, ClockConfig.class})
class EventSearchControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean EventService eventService;
    @MockitoBean JwtService jwtService;

    @Test
    void searchEndpointIsNotCapturedByIdPath() throws Exception {
        when(eventService.search(any())).thenReturn(List.of(new EventResponse(1L, "CONF-1",
                "Java Conf", "Mumbai Hall", "conference", Instant.parse("2026-12-20T10:00:00Z"),
                new BigDecimal("499.00"), 100)));
        mvc.perform(get("/api/events/search").param("name", "java")
                        .with(user("anas").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("CONF-1"));
    }

    @Test
    void searchParsesAllFiltersIncludingLocalDateTimes() throws Exception {
        when(eventService.search(any())).thenReturn(List.of());
        mvc.perform(get("/api/events/search")
                        .param("name", "java").param("venue", "mumbai").param("category", "conference")
                        .param("from", "2026-12-01T00:00:00").param("to", "2026-12-31T23:59:59")
                        .param("minPrice", "100").param("maxPrice", "1000")
                        .with(user("anas").roles("USER")))
                .andExpect(status().isOk());
        ArgumentCaptor<EventSearchCriteria> captor = ArgumentCaptor.forClass(EventSearchCriteria.class);
        verify(eventService).search(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().name()).isEqualTo("java");
        org.assertj.core.api.Assertions.assertThat(captor.getValue().from())
                .isEqualTo(Instant.parse("2026-12-01T00:00:00Z"));
        org.assertj.core.api.Assertions.assertThat(captor.getValue().maxPrice())
                .isEqualByComparingTo("1000");
    }

    @Test
    void searchMinGreaterThanMaxReturns400() throws Exception {
        when(eventService.search(any()))
                .thenThrow(ApiException.badRequest("minPrice must not exceed maxPrice"));
        mvc.perform(get("/api/events/search").param("minPrice", "1000").param("maxPrice", "100")
                        .with(user("anas").roles("USER")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createAcceptsLocalDateTimeWithoutZone() throws Exception {
        when(eventService.create(any())).thenReturn(new EventResponse(1L, "CONF-1", "Java Conf",
                "Mumbai Hall", "conference", Instant.parse("2026-12-20T10:00:00Z"),
                new BigDecimal("499.00"), 100));
        mvc.perform(post("/api/events").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CONF-1\",\"name\":\"Java Conf\",\"venue\":\"Mumbai Hall\","
                                + "\"category\":\"conference\",\"startsAt\":\"2026-12-20T10:00:00\","
                                + "\"ticketPrice\":499.00,\"seatsAvailable\":100}"))
                .andExpect(status().isCreated());
    }
}
