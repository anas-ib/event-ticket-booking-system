package com.ibrahimanas.ticketing.booking;

import com.ibrahimanas.ticketing.auth.UserAccount;
import com.ibrahimanas.ticketing.event.Event;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * A stored booking: who booked, which event, how many tickets, the total price captured
 * at booking time, when it was booked, and its status.
 */
@Entity
@Table(name = "bookings")
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false)
    private int tickets;

    @Column(name = "total_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPrice;

    @Column(name = "booked_at", nullable = false)
    private Instant bookedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    protected Booking() {
        // JPA
    }

    public Booking(UserAccount user, Event event, int tickets, BigDecimal totalPrice,
                   Instant bookedAt, BookingStatus status) {
        this.user = user;
        this.event = event;
        this.tickets = tickets;
        this.totalPrice = totalPrice;
        this.bookedAt = bookedAt;
        this.status = status;
    }

    /** Creates a CONFIRMED booking, capturing total price at booking time. */
    public static Booking confirmed(UserAccount user, Event event, int tickets, Instant bookedAt) {
        BigDecimal total = event.getTicketPrice().multiply(BigDecimal.valueOf(tickets));
        return new Booking(user, event, tickets, total, bookedAt, BookingStatus.CONFIRMED);
    }

    public Long getId() { return id; }
    void setId(Long id) { this.id = id; }
    public UserAccount getUser() { return user; }
    public Event getEvent() { return event; }
    public int getTickets() { return tickets; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public Instant getBookedAt() { return bookedAt; }
    public BookingStatus getStatus() { return status; }
    void setStatus(BookingStatus status) { this.status = status; }
}
