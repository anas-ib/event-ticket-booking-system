package com.ibrahimanas.ticketing.booking;

import com.ibrahimanas.ticketing.auth.UserAccount;
import com.ibrahimanas.ticketing.auth.UserRepository;
import com.ibrahimanas.ticketing.booking.dto.BookingResponse;
import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.event.Event;
import com.ibrahimanas.ticketing.event.EventRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Booking rules: valid ticket count, no past events, atomic seat decrement. */
@Service
public class BookingService {
    private final EventRepository events;
    private final BookingRepository bookings;
    private final UserRepository users;
    private final Clock clock;

    public BookingService(EventRepository events, BookingRepository bookings,
                          UserRepository users, Clock clock) {
        this.events = events;
        this.bookings = bookings;
        this.users = users;
        this.clock = clock;
    }

    /**
     * Books {@code tickets} seats for a user in one transaction: the guarded decrement
     * ({@code ... WHERE seats_available >= :n}) and the booking insert commit together,
     * so parallel requests can never oversell and a failed booking never moves seats.
     *
     * @throws ApiException 401 unknown user, 404 unknown event, 409 event already started
     *                      or not enough seats available
     */
    @Transactional
    public BookingResponse book(Long userId, Long eventId, int tickets) {
        UserAccount user = users.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("User no longer exists"));
        Event event = events.findById(eventId)
                .orElseThrow(() -> ApiException.notFound("Event not found: " + eventId));
        if (!event.getStartsAt().isAfter(Instant.now(clock))) {
            throw ApiException.conflict("Event has already started");
        }
        if (tickets > event.getSeatsAvailable()) {
            throw ApiException.conflict("Not enough seats available");
        }
        if (events.decrementSeats(eventId, tickets) == 0) {
            throw ApiException.conflict("Not enough seats available");
        }
        Booking booking = Booking.confirmed(user, event, tickets, Instant.now(clock));
        return BookingResponse.from(bookings.save(booking));
    }

    /** Lists only the given user's bookings, newest first. */
    @Transactional(readOnly = true)
    public List<BookingResponse> myBookings(Long userId) {
        return bookings.findByUserIdOrderByBookedAtDesc(userId).stream()
                .map(BookingResponse::from)
                .toList();
    }

    /**
     * Cancels a booking and returns its seats in the same transaction. The guarded status
     * transition guarantees seats are restored exactly once.
     *
     * @throws ApiException 404 unknown booking, 403 not the owner, 409 already cancelled
     *                      or the event has already started
     */
    @Transactional
    public BookingResponse cancel(Long userId, Long bookingId) {
        Booking booking = requireOwnedBooking(userId, bookingId);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw ApiException.conflict("Booking is already cancelled");
        }
        if (!booking.getEvent().getStartsAt().isAfter(Instant.now(clock))) {
            throw ApiException.conflict("Event has already started");
        }
        int updated = bookings.markCancelled(bookingId,
                BookingStatus.CONFIRMED, BookingStatus.CANCELLED);
        if (updated == 0) {
            throw ApiException.conflict("Booking is already cancelled");
        }
        events.incrementSeats(booking.getEvent().getId(), booking.getTickets());
        booking.setStatus(BookingStatus.CANCELLED);
        return BookingResponse.from(booking);
    }

    private Booking requireOwnedBooking(Long userId, Long bookingId) {
        Booking booking = bookings.findById(bookingId)
                .orElseThrow(() -> ApiException.notFound("Booking not found: " + bookingId));
        if (!booking.getUser().getId().equals(userId)) {
            throw ApiException.forbidden("Only the booking owner can cancel it");
        }
        return booking;
    }
}
