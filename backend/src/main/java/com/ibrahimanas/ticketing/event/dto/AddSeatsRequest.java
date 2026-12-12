package com.ibrahimanas.ticketing.event.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.ibrahimanas.ticketing.common.StrictIntegerDeserializer;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Add-seats payload, e.g. {@code {"seats": 50}}. Must be a positive whole number. */
public record AddSeatsRequest(
        @NotNull(message = "Seats is required")
        @Min(value = 1, message = "Seats must be at least 1")
        @JsonDeserialize(using = StrictIntegerDeserializer.class) Integer seats) {
}
