package com.ibrahimanas.ticketing.event.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.ibrahimanas.ticketing.common.FlexibleInstantDeserializer;
import com.ibrahimanas.ticketing.common.StrictIntegerDeserializer;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

/** Create/update payload for an event. */
public record EventRequest(
        @NotBlank(message = "Event code is required") @Size(max = 60) String code,
        @NotBlank(message = "Name is required") @Size(max = 200) String name,
        @NotBlank(message = "Venue is required") @Size(max = 200) String venue,
        @NotBlank(message = "Category is required") @Size(max = 80) String category,
        @NotNull(message = "Start date and time is required")
        @JsonDeserialize(using = FlexibleInstantDeserializer.class) Instant startsAt,
        @NotNull(message = "Ticket price is required")
        @DecimalMin(value = "0.00", message = "Ticket price cannot be negative") BigDecimal ticketPrice,
        @NotNull(message = "Seats available is required")
        @Min(value = 0, message = "Seats available cannot be negative")
        @JsonDeserialize(using = StrictIntegerDeserializer.class) Integer seatsAvailable) {
}
