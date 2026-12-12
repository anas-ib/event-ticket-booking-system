package com.ibrahimanas.ticketing.event.dto;

import com.ibrahimanas.ticketing.event.Event;
import java.math.BigDecimal;
import java.time.Instant;

/** Public view of an event. */
public record EventResponse(Long id, String code, String name, String venue, String category,
                            Instant startsAt, BigDecimal ticketPrice, int seatsAvailable) {
    /** Copy with a different remaining-seat count (after an atomic seat update). */
    public EventResponse withSeatsAvailable(int seats) {
        return new EventResponse(id, code, name, venue, category, startsAt, ticketPrice, seats);
    }

    public static EventResponse from(Event event) {
        return new EventResponse(event.getId(), event.getCode(), event.getName(), event.getVenue(),
                event.getCategory(), event.getStartsAt(), event.getTicketPrice(),
                event.getSeatsAvailable());
    }
}
