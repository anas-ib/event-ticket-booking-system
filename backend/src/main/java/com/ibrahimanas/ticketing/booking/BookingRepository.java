package com.ibrahimanas.ticketing.booking;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Persistence for {@link Booking}. */
public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByUserIdOrderByBookedAtDesc(Long userId);

    boolean existsByEventId(Long eventId);

    /**
     * Guarded status transition: only a CONFIRMED booking can become CANCELLED, so seats
     * are restored exactly once even under concurrent cancel requests.
     *
     * @return 1 when this call performed the transition, 0 when it was already cancelled
     */
    @Modifying
    @Query("update Booking b set b.status = :cancelled where b.id = :id and b.status = :confirmed")
    int markCancelled(@Param("id") Long id,
                      @Param("confirmed") BookingStatus confirmed,
                      @Param("cancelled") BookingStatus cancelled);
}
