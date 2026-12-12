package com.ibrahimanas.ticketing.event;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ibrahimanas.ticketing.booking.BookingRepository;
import com.ibrahimanas.ticketing.common.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class DeleteEventWithBookingsTest {
    @Mock EventRepository events;
    @Mock BookingRepository bookings;

    @Test
    void deletingEventWithBookingsReturns409AndKeepsEvent() {
        EventService service = new EventService(events, bookings, Clock.systemUTC());
        Event event = EventServiceTest.event(1L, "CONF-1", Instant.now().plusSeconds(86400));
        when(events.findById(1L)).thenReturn(Optional.of(event));
        when(bookings.existsByEventId(1L)).thenReturn(true);
        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> org.assertj.core.api.Assertions
                        .assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.CONFLICT));
        verify(events, never()).delete(event);
    }
}
