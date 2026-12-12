package com.ibrahimanas.ticketing.booking.dto;

import com.ibrahimanas.ticketing.booking.Booking;
import com.ibrahimanas.ticketing.booking.BookingStatus;
import java.math.BigDecimal;
import java.time.Instant;

/** Public view of a booking, including the event details the UI needs. */
public record BookingResponse(Long id, Long eventId, String eventCode, String eventName,
                              String venue, Instant startsAt, int tickets,
                              BigDecimal totalPrice, Instant bookedAt, BookingStatus status) {
    public static BookingResponse from(Booking booking) {
        return new BookingResponse(booking.getId(), booking.getEvent().getId(),
                booking.getEvent().getCode(), booking.getEvent().getName(),
                booking.getEvent().getVenue(), booking.getEvent().getStartsAt(),
                booking.getTickets(), booking.getTotalPrice(), booking.getBookedAt(),
                booking.getStatus());
    }
}
