package com.ibrahimanas.ticketing.booking.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.ibrahimanas.ticketing.common.StrictIntegerDeserializer;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Booking payload, e.g. {@code {"tickets": 2}}. The strict deserializer rejects 1.5 and
 * "2" instead of coercing them; validation rejects 0, negatives and null.
 */
public record BookRequest(
        @NotNull(message = "Tickets is required")
        @Min(value = 1, message = "Tickets must be at least 1")
        @JsonDeserialize(using = StrictIntegerDeserializer.class) Integer tickets) {
}
