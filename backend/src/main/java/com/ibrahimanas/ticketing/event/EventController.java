package com.ibrahimanas.ticketing.event;

import com.ibrahimanas.ticketing.event.dto.AddSeatsRequest;
import com.ibrahimanas.ticketing.event.dto.EventRequest;
import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.common.FlexibleInstantDeserializer;
import com.ibrahimanas.ticketing.event.dto.EventResponse;
import com.ibrahimanas.ticketing.event.dto.EventSearchCriteria;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Event endpoints. Create/update/delete are admin-only; listing needs any login. */
@RestController
@RequestMapping("/api/events")
@Tag(name = "Events")
public class EventController {
    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    /** Adds a new event (admin only, 201). */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a new event (admin only)")
    public EventResponse create(@Valid @RequestBody EventRequest request) {
        return eventService.create(request);
    }

    /** Views all upcoming events. */
    @GetMapping
    @Operation(summary = "List upcoming events")
    public List<EventResponse> listUpcoming() {
        return eventService.listUpcoming();
    }

    /**
     * Searches upcoming events by name, venue, category, date range and price range.
     * Declared as a literal path so it is never captured by {@code /{id}}.
     */
    @GetMapping("/search")
    @Operation(summary = "Search upcoming events")
    public List<EventResponse> search(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String venue,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {
        EventSearchCriteria criteria = new EventSearchCriteria(name, venue, category,
                parseInstant(from), parseInstant(to), minPrice, maxPrice);
        return eventService.search(criteria);
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return FlexibleInstantDeserializer.parse(value.trim());
        } catch (RuntimeException e) {
            throw ApiException.badRequest(
                    "Invalid date/time value: " + value);
        }
    }

    /** Updates an event's details (admin only). */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update an event (admin only)")
    public EventResponse update(@PathVariable Long id, @Valid @RequestBody EventRequest request) {
        return eventService.update(id, request);
    }

    /** Adds seats to an event (admin only). */
    @PostMapping("/{id}/add-seats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add seats to an event (admin only)")
    public EventResponse addSeats(@PathVariable Long id,
                                  @Valid @RequestBody AddSeatsRequest request) {
        return eventService.addSeats(id, request.seats());
    }

    /** Deletes an event (admin only, 204). */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an event (admin only)")
    public void delete(@PathVariable Long id) {
        eventService.delete(id);
    }
}
