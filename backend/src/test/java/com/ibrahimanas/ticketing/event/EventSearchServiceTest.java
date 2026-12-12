package com.ibrahimanas.ticketing.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.event.dto.EventResponse;
import com.ibrahimanas.ticketing.event.dto.EventSearchCriteria;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class EventSearchServiceTest {
    static final Instant NOW = Instant.parse("2026-12-12T12:00:00Z");
    @Mock EventRepository events;
    EventService service;

    @BeforeEach
    void setUp() {
        service = new EventService(events, org.mockito.Mockito.mock(com.ibrahimanas.ticketing.booking.BookingRepository.class), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void searchDelegatesCombinedFiltersAndReturnsMatches() {
        Event match = EventServiceTest.event(1L, "CONF-1", NOW.plusSeconds(86400));
        when(events.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(match));
        EventSearchCriteria criteria = new EventSearchCriteria("java", "mumbai", "conference",
                NOW, NOW.plusSeconds(7 * 86400), new BigDecimal("100"), new BigDecimal("1000"));
        List<EventResponse> result = service.search(criteria);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).code()).isEqualTo("CONF-1");
    }

    @Test
    void searchWithNoFiltersReturnsUpcoming() {
        when(events.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());
        assertThat(service.search(EventSearchCriteria.empty())).isEmpty();
    }

    @Test
    void minPriceGreaterThanMaxPriceIs400() {
        EventSearchCriteria criteria = new EventSearchCriteria(null, null, null, null, null,
                new BigDecimal("1000"), new BigDecimal("100"));
        assertThatThrownBy(() -> service.search(criteria))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void fromAfterToIs400() {
        EventSearchCriteria criteria = new EventSearchCriteria(null, null, null,
                NOW.plusSeconds(86400), NOW, null, null);
        assertThatThrownBy(() -> service.search(criteria))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void negativeMinPriceIs400() {
        EventSearchCriteria criteria = new EventSearchCriteria(null, null, null, null, null,
                new BigDecimal("-1"), null);
        assertThatThrownBy(() -> service.search(criteria))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void equalBoundariesAreAllowed() {
        when(events.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());
        EventSearchCriteria criteria = new EventSearchCriteria(null, null, null, NOW, NOW,
                new BigDecimal("499"), new BigDecimal("499"));
        assertThat(service.search(criteria)).isEmpty();
    }
}
