package com.ibrahimanas.ticketing.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ibrahimanas.ticketing.auth.Role;
import com.ibrahimanas.ticketing.auth.UserAccount;
import com.ibrahimanas.ticketing.auth.UserRepository;
import com.ibrahimanas.ticketing.booking.dto.BookingResponse;
import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.event.Event;
import com.ibrahimanas.ticketing.event.EventRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
    static final Instant NOW = Instant.parse("2026-12-12T12:00:00Z");
    @Mock EventRepository events;
    @Mock BookingRepository bookings;
    @Mock UserRepository users;
    BookingService service;
    UserAccount user;
    Event event;

    @BeforeEach
    void setUp() {
        service = new BookingService(events, bookings, users, Clock.fixed(NOW, ZoneOffset.UTC));
        user = new UserAccount("Ibrahim", "anas@example.com", "hashed", Role.USER, NOW);
        event = new Event("CONF-1", "Java Conf", "Mumbai Hall", "conference",
                NOW.plusSeconds(86400), new BigDecimal("499.00"), 10);
    }

    @Test
    void bookStoresBookingWithTotalPriceAndDecrementsSeatsAtomically() {
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(events.findById(2L)).thenReturn(Optional.of(event));
        when(events.decrementSeats(2L, 3)).thenReturn(1);
        when(bookings.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse response = service.book(1L, 2L, 3);

        verify(events).decrementSeats(2L, 3);
        ArgumentCaptor<Booking> captor = ArgumentCaptor.forClass(Booking.class);
        verify(bookings).save(captor.capture());
        Booking saved = captor.getValue();
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getEvent()).isSameAs(event);
        assertThat(saved.getTickets()).isEqualTo(3);
        assertThat(saved.getTotalPrice()).isEqualByComparingTo("1497.00");
        assertThat(saved.getBookedAt()).isEqualTo(NOW);
        assertThat(saved.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(response.totalPrice()).isEqualByComparingTo("1497.00");
        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(response.eventCode()).isEqualTo("CONF-1");
    }

    @Test
    void bookRejectsMoreTicketsThanSeatsAvailable() {
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(events.findById(2L)).thenReturn(Optional.of(event));
        assertThatThrownBy(() -> service.book(1L, 2L, 11))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.CONFLICT));
        verify(events, never()).decrementSeats(any(), eq(11));
        verify(bookings, never()).save(any());
    }

    @Test
    void bookRejectsWhenGuardedDecrementLosesRace() {
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(events.findById(2L)).thenReturn(Optional.of(event));
        when(events.decrementSeats(2L, 10)).thenReturn(0);
        assertThatThrownBy(() -> service.book(1L, 2L, 10))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.CONFLICT));
        verify(bookings, never()).save(any());
    }

    @Test
    void bookRejectsEventThatAlreadyStarted() {
        Event started = new Event("OLD-1", "Old", "Hall", "concert",
                NOW.minusSeconds(60), new BigDecimal("100"), 10);
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(events.findById(2L)).thenReturn(Optional.of(started));
        assertThatThrownBy(() -> service.book(1L, 2L, 1))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.CONFLICT));
        verify(bookings, never()).save(any());
    }

    @Test
    void bookRejectsEventStartingExactlyNow() {
        Event starting = new Event("NOW-1", "Now", "Hall", "concert",
                NOW, new BigDecimal("100"), 10);
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(events.findById(2L)).thenReturn(Optional.of(starting));
        assertThatThrownBy(() -> service.book(1L, 2L, 1))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void bookMissingEventReturns404() {
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(events.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.book(1L, 99L, 1))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void bookWithUnknownUserReturns401() {
        when(users.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.book(99L, 2L, 1))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
