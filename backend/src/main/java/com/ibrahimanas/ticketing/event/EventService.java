package com.ibrahimanas.ticketing.event;

import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.event.dto.EventRequest;
import com.ibrahimanas.ticketing.event.dto.EventResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Event management and discovery rules. */
@Service
public class EventService {
    private final EventRepository events;
    private final Clock clock;

    public EventService(EventRepository events, Clock clock) {
        this.events = events;
        this.clock = clock;
    }

    /**
     * Creates an event. The code must be unique ignoring case; the database unique index
     * on {@code LOWER(code)} backs this check under concurrency.
     *
     * @throws ApiException 409 when the code already exists
     */
    @Transactional
    public EventResponse create(EventRequest request) {
        String code = request.code().trim();
        if (events.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("Event code already exists: " + code);
        }
        Event event = new Event(code, trim(request.name()), trim(request.venue()),
                trim(request.category()), request.startsAt(), request.ticketPrice(),
                request.seatsAvailable());
        return EventResponse.from(events.save(event));
    }

    /**
     * Updates an event, keeping code uniqueness against every other event.
     *
     * @throws ApiException 404 when missing, 409 when the code belongs to another event
     */
    @Transactional
    public EventResponse update(Long id, EventRequest request) {
        Event event = findOrThrow(id);
        String code = request.code().trim();
        if (events.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw ApiException.conflict("Event code already exists: " + code);
        }
        event.update(code, trim(request.name()), trim(request.venue()),
                trim(request.category()), request.startsAt(), request.ticketPrice(),
                request.seatsAvailable());
        return EventResponse.from(events.save(event));
    }

    /** Deletes an event. @throws ApiException 404 when missing */
    @Transactional
    public void delete(Long id) {
        events.delete(findOrThrow(id));
    }

    /** Lists events that have not started yet, soonest first. */
    @Transactional(readOnly = true)
    public List<EventResponse> listUpcoming() {
        return events.findByStartsAtAfterOrderByStartsAtAsc(Instant.now(clock)).stream()
                .map(EventResponse::from)
                .toList();
    }

    private static String trim(String value) {
        return value.trim();
    }

    Event findOrThrow(Long id) {
        return events.findById(id)
                .orElseThrow(() -> ApiException.notFound("Event not found: " + id));
    }
}
