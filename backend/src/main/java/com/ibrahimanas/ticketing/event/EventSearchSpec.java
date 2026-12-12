package com.ibrahimanas.ticketing.event;

import com.ibrahimanas.ticketing.event.dto.EventSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * Builds the JPA Specification for event search. Search is upcoming-only, text filters are
 * case-insensitive substring matches, and date/price bounds are inclusive.
 */
public final class EventSearchSpec {
    private EventSearchSpec() {
    }

    public static Specification<Event> from(EventSearchCriteria criteria, Instant now) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.greaterThan(root.get("startsAt"), now));
            if (hasText(criteria.name())) {
                predicates.add(cb.like(cb.lower(root.get("name")), contains(criteria.name())));
            }
            if (hasText(criteria.venue())) {
                predicates.add(cb.like(cb.lower(root.get("venue")), contains(criteria.venue())));
            }
            if (hasText(criteria.category())) {
                predicates.add(cb.like(cb.lower(root.get("category")), contains(criteria.category())));
            }
            if (criteria.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startsAt"), criteria.from()));
            }
            if (criteria.to() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("startsAt"), criteria.to()));
            }
            if (criteria.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("ticketPrice"), criteria.minPrice()));
            }
            if (criteria.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("ticketPrice"), criteria.maxPrice()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String contains(String value) {
        return "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
