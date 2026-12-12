package com.ibrahimanas.ticketing.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.event.dto.EventRequest;
import com.ibrahimanas.ticketing.event.dto.EventResponse;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {
    static final Instant NOW = Instant.parse("2026-12-12T12:00:00Z");
    @Mock EventRepository events;
    EventService service;

    @BeforeEach
    void setUp() {
        service = new EventService(events, org.mockito.Mockito.mock(com.ibrahimanas.ticketing.booking.BookingRepository.class), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    static EventRequest request(String code) {
        return new EventRequest(code, "Java Conf", "Mumbai Hall", "conference",
                NOW.plusSeconds(86400), new BigDecimal("499.00"), 100);
    }

    static Event event(long id, String code, Instant startsAt) {
        Event e = new Event(code, "Java Conf", "Mumbai Hall", "conference",
                startsAt, new BigDecimal("499.00"), 100);
        e.setId(id);
        return e;
    }

    @Test
    void createSavesEventAndReturnsResponse() {
        when(events.existsByCodeIgnoreCase("CONF-1")).thenReturn(false);
        when(events.save(any())).thenAnswer(inv -> inv.getArgument(0));
        EventResponse response = service.create(request("CONF-1"));
        assertThat(response.code()).isEqualTo("CONF-1");
        assertThat(response.seatsAvailable()).isEqualTo(100);
        assertThat(response.ticketPrice()).isEqualByComparingTo("499.00");
    }

    @Test
    void createRejectsDuplicateCodeCaseInsensitively() {
        when(events.existsByCodeIgnoreCase("conf-1")).thenReturn(true);
        assertThatThrownBy(() -> service.create(request("conf-1")))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.CONFLICT));
        verify(events, never()).save(any());
    }

    @Test
    void updateChangesFields() {
        Event existing = event(1L, "CONF-1", NOW.plusSeconds(3600));
        when(events.findById(1L)).thenReturn(Optional.of(existing));
        when(events.existsByCodeIgnoreCaseAndIdNot("CONF-2", 1L)).thenReturn(false);
        when(events.save(any())).thenAnswer(inv -> inv.getArgument(0));
        EventResponse response = service.update(1L, request("CONF-2"));
        assertThat(response.code()).isEqualTo("CONF-2");
    }

    @Test
    void updateRejectsCodeUsedByAnotherEvent() {
        when(events.findById(1L)).thenReturn(Optional.of(event(1L, "CONF-1", NOW.plusSeconds(3600))));
        when(events.existsByCodeIgnoreCaseAndIdNot("CONF-2", 1L)).thenReturn(true);
        assertThatThrownBy(() -> service.update(1L, request("CONF-2")))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void updateKeepingOwnCodeIsAllowed() {
        when(events.findById(1L)).thenReturn(Optional.of(event(1L, "CONF-1", NOW.plusSeconds(3600))));
        when(events.existsByCodeIgnoreCaseAndIdNot("conf-1", 1L)).thenReturn(false);
        when(events.save(any())).thenAnswer(inv -> inv.getArgument(0));
        assertThat(service.update(1L, request("conf-1")).code()).isEqualTo("conf-1");
    }

    @Test
    void updateMissingEventReturns404() {
        when(events.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(99L, request("X-1")))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void deleteRemovesExistingEvent() {
        Event existing = event(1L, "CONF-1", NOW.plusSeconds(3600));
        when(events.findById(1L)).thenReturn(Optional.of(existing));
        service.delete(1L);
        verify(events).delete(existing);
    }

    @Test
    void deleteMissingEventReturns404() {
        when(events.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void listReturnsUpcomingEventsOnly() {
        Event future = event(1L, "FUTURE", NOW.plusSeconds(3600));
        when(events.findByStartsAtAfterOrderByStartsAtAsc(NOW)).thenReturn(List.of(future));
        List<EventResponse> result = service.listUpcoming();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).code()).isEqualTo("FUTURE");
    }
}
