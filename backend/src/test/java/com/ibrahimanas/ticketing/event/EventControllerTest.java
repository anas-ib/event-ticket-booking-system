package com.ibrahimanas.ticketing.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ibrahimanas.ticketing.auth.JwtService;
import com.ibrahimanas.ticketing.auth.SecurityConfig;
import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.common.ClockConfig;
import com.ibrahimanas.ticketing.event.dto.EventResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EventController.class)
@Import({SecurityConfig.class, ClockConfig.class})
class EventControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean EventService eventService;
    @MockitoBean JwtService jwtService;

    static final String BODY = "{\"code\":\"CONF-1\",\"name\":\"Java Conf\",\"venue\":\"Mumbai Hall\","
            + "\"category\":\"conference\",\"startsAt\":\"2026-12-20T10:00:00Z\","
            + "\"ticketPrice\":499.00,\"seatsAvailable\":100}";

    EventResponse sample() {
        return new EventResponse(1L, "CONF-1", "Java Conf", "Mumbai Hall", "conference",
                Instant.parse("2026-12-20T10:00:00Z"), new BigDecimal("499.00"), 100);
    }

    @Test
    void adminCanCreateEvent() throws Exception {
        when(eventService.create(any())).thenReturn(sample());
        mvc.perform(post("/api/events").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("CONF-1"));
    }

    @Test
    void nonAdminCannotCreateEvent() throws Exception {
        mvc.perform(post("/api/events").with(user("anas").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void unauthenticatedCannotListEvents() throws Exception {
        mvc.perform(get("/api/events")).andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUserCanListUpcomingEvents() throws Exception {
        when(eventService.listUpcoming()).thenReturn(List.of(sample()));
        mvc.perform(get("/api/events").with(user("anas").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("CONF-1"));
    }

    @Test
    void duplicateCodeReturns409() throws Exception {
        when(eventService.create(any()))
                .thenThrow(ApiException.conflict("Event code already exists: CONF-1"));
        mvc.perform(post("/api/events").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidEventReturns400() throws Exception {
        mvc.perform(post("/api/events").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"\",\"name\":\"\",\"venue\":\"\",\"category\":\"\","
                                + "\"startsAt\":null,\"ticketPrice\":-5,\"seatsAvailable\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.code").exists());
    }

    @Test
    void adminCanUpdateEvent() throws Exception {
        when(eventService.update(eq(1L), any())).thenReturn(sample());
        mvc.perform(put("/api/events/1").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
    }

    @Test
    void nonAdminCannotUpdateOrDelete() throws Exception {
        mvc.perform(put("/api/events/1").with(user("anas").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/events/1").with(user("anas").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanDeleteEvent() throws Exception {
        mvc.perform(delete("/api/events/1").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNoContent());
    }

    @Test
    void updateMissingEventReturns404() throws Exception {
        when(eventService.update(eq(99L), any())).thenThrow(ApiException.notFound("Event not found: 99"));
        mvc.perform(put("/api/events/99").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound());
    }
}
