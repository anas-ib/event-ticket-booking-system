package com.ibrahimanas.ticketing.event;

import com.ibrahimanas.ticketing.booking.BookingRepository;
import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.event.dto.EventRequest;
import com.ibrahimanas.ticketing.event.dto.EventResponse;
import com.ibrahimanas.ticketing.event.dto.EventSearchCriteria;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Event management and discovery rules. */
@Service
public class EventService {
    private final EventRepository events;
    private final BookingRepository bookings;
    private final Clock clock;

    public EventService(EventRepository events, BookingRepository bookings, Clock clock) {
        this.events = events;
        this.bookings = bookings;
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

    /**
     * Deletes an event with no bookings. Events that have bookings are kept so booking
     * history is never silently erased.
     *
     * @throws ApiException 404 when missing, 409 when bookings exist
     */
    @Transactional
    public void delete(Long id) {
        Event event = findOrThrow(id);
        if (bookings.existsByEventId(id)) {
            throw ApiException.conflict("Event has bookings and cannot be deleted");
        }
        events.delete(event);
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

    /**
     * Searches upcoming events; all supplied filters combine (AND) and bounds are inclusive.
     *
     * @throws ApiException 400 when a range is inverted or a price bound is negative
     */
    @Transactional(readOnly = true)
    public List<EventResponse> search(EventSearchCriteria criteria) {
        if (criteria.minPrice() != null && criteria.minPrice().signum() < 0) {
            throw ApiException.badRequest("minPrice cannot be negative");
        }
        if (criteria.maxPrice() != null && criteria.maxPrice().signum() < 0) {
            throw ApiException.badRequest("maxPrice cannot be negative");
        }
        if (criteria.minPrice() != null && criteria.maxPrice() != null
                && criteria.minPrice().compareTo(criteria.maxPrice()) > 0) {
            throw ApiException.badRequest("minPrice must not exceed maxPrice");
        }
        if (criteria.from() != null && criteria.to() != null
                && criteria.from().isAfter(criteria.to())) {
            throw ApiException.badRequest("from must not be after to");
        }
        return events.findAll(EventSearchSpec.from(criteria, Instant.now(clock)),
                        Sort.by(Sort.Direction.ASC, "startsAt")).stream()
                .map(EventResponse::from)
                .toList();
    }

    /**
     * Adds seats to an event with one atomic increment.
     *
     * @throws ApiException 404 when the event does not exist
     */
    @Transactional
    public EventResponse addSeats(Long id, int seats) {
        Event event = findOrThrow(id);
        events.incrementSeats(id, seats);
        return EventResponse.from(event).withSeatsAvailable(event.getSeatsAvailable() + seats);
    }

    Event findOrThrow(Long id) {
        return events.findById(id)
                .orElseThrow(() -> ApiException.notFound("Event not found: " + id));
    }
}
