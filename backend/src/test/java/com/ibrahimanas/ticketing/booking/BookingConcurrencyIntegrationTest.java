package com.ibrahimanas.ticketing.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.ibrahimanas.ticketing.auth.Role;
import com.ibrahimanas.ticketing.auth.UserAccount;
import com.ibrahimanas.ticketing.auth.UserRepository;
import com.ibrahimanas.ticketing.common.AbstractIntegrationTest;
import com.ibrahimanas.ticketing.common.ApiException;
import com.ibrahimanas.ticketing.event.Event;
import com.ibrahimanas.ticketing.event.EventRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Proves the guarded seat decrement cannot oversell: 10 parallel requests race for
 * 5 seats against a real PostgreSQL; exactly 5 bookings may succeed.
 */
class BookingConcurrencyIntegrationTest extends AbstractIntegrationTest {
    @Autowired BookingService bookingService;
    @Autowired UserRepository users;
    @Autowired EventRepository events;
    @Autowired BookingRepository bookings;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.execute("DELETE FROM bookings");
        jdbc.execute("DELETE FROM events");
        jdbc.execute("DELETE FROM users");
    }

    @Test
    void parallelBookingsNeverOversell() throws Exception {
        UserAccount user = users.save(new UserAccount("Ibrahim", "anas@example.com", "hashed",
                Role.USER, Instant.now()));
        Event event = events.save(new Event("RACE-1", "Race Night", "Arena", "sports",
                Instant.now().plusSeconds(86400), new BigDecimal("100.00"), 5));

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    bookingService.book(user.getId(), event.getId(), 1);
                    return true;
                } catch (ApiException e) {
                    return false;
                }
            }));
        }
        start.countDown();
        int successes = 0;
        for (Future<Boolean> future : futures) {
            if (future.get(30, TimeUnit.SECONDS)) {
                successes++;
            }
        }
        pool.shutdownNow();

        assertThat(successes).isEqualTo(5);
        assertThat(events.findById(event.getId()).orElseThrow().getSeatsAvailable()).isZero();
        assertThat(bookings.count()).isEqualTo(5);
        assertThat(bookings.findAll()).allSatisfy(b -> {
            assertThat(b.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
            assertThat(b.getTotalPrice()).isEqualByComparingTo("100.00");
        });
    }

    @Test
    void failedBookingLeavesSeatsUnchanged() {
        UserAccount user = users.save(new UserAccount("Ibrahim", "anas@example.com", "hashed",
                Role.USER, Instant.now()));
        Event event = events.save(new Event("SMALL-1", "Small Gig", "Club", "concert",
                Instant.now().plusSeconds(86400), new BigDecimal("50.00"), 2));
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> bookingService.book(user.getId(), event.getId(), 3))
                .isInstanceOf(ApiException.class);
        assertThat(events.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(2);
        assertThat(bookings.count()).isZero();
    }
}
