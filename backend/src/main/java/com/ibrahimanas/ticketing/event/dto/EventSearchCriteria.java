package com.ibrahimanas.ticketing.event.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** Optional search filters; every present filter must match (AND). Bounds are inclusive. */
public record EventSearchCriteria(String name, String venue, String category,
                                  Instant from, Instant to,
                                  BigDecimal minPrice, BigDecimal maxPrice) {
    public static EventSearchCriteria empty() {
        return new EventSearchCriteria(null, null, null, null, null, null, null);
    }
}
