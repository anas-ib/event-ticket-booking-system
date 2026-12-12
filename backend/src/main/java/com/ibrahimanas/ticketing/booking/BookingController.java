package com.ibrahimanas.ticketing.booking;

import com.ibrahimanas.ticketing.auth.AuthenticatedUser;
import com.ibrahimanas.ticketing.booking.dto.BookRequest;
import com.ibrahimanas.ticketing.booking.dto.BookingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Booking endpoints. The booking user always comes from the verified JWT. */
@RestController
@Tag(name = "Bookings")
public class BookingController {
    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /** Books tickets for an event (201). Seats decrease by the ticket count. */
    @PostMapping("/api/events/{id}/book")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Book tickets for an event")
    public BookingResponse book(@AuthenticationPrincipal AuthenticatedUser user,
                                @PathVariable Long id,
                                @Valid @RequestBody BookRequest request) {
        return bookingService.book(user.id(), id, request.tickets());
    }
}
