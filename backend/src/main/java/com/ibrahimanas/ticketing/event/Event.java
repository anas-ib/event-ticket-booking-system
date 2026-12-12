package com.ibrahimanas.ticketing.event;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * An event that can be booked. {@code seatsAvailable} is the remaining seat count;
 * it is only changed through the guarded updates in {@link EventRepository} or by an
 * admin explicitly setting the remaining count on update.
 */
@Entity
@Table(name = "events")
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 200)
    private String venue;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ticket_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal ticketPrice;

    @Column(name = "seats_available", nullable = false)
    private int seatsAvailable;

    protected Event() {
        // JPA
    }

    public Event(String code, String name, String venue, String category, Instant startsAt,
                 BigDecimal ticketPrice, int seatsAvailable) {
        this.code = code;
        this.name = name;
        this.venue = venue;
        this.category = category;
        this.startsAt = startsAt;
        this.ticketPrice = ticketPrice;
        this.seatsAvailable = seatsAvailable;
    }

    /** Applies an admin update. {@code seatsAvailable} sets the remaining seats directly. */
    public void update(String code, String name, String venue, String category, Instant startsAt,
                       BigDecimal ticketPrice, int seatsAvailable) {
        this.code = code;
        this.name = name;
        this.venue = venue;
        this.category = category;
        this.startsAt = startsAt;
        this.ticketPrice = ticketPrice;
        this.seatsAvailable = seatsAvailable;
    }

    public Long getId() { return id; }
    void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getVenue() { return venue; }
    public String getCategory() { return category; }
    public Instant getStartsAt() { return startsAt; }
    public BigDecimal getTicketPrice() { return ticketPrice; }
    public int getSeatsAvailable() { return seatsAvailable; }
}
