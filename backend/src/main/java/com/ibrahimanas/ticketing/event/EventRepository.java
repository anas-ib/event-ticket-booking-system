package com.ibrahimanas.ticketing.event;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Persistence for {@link Event}; code lookups are case-insensitive. */
public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    List<Event> findByStartsAtAfterOrderByStartsAtAsc(Instant instant);

    /**
     * Atomically takes seats only when enough remain. This single guarded UPDATE is what
     * makes overselling impossible under concurrency.
     *
     * @return 1 when seats were taken, 0 when fewer than {@code tickets} remain
     */
    @Modifying
    @Query("update Event e set e.seatsAvailable = e.seatsAvailable - :tickets "
            + "where e.id = :id and e.seatsAvailable >= :tickets")
    int decrementSeats(@Param("id") Long id, @Param("tickets") int tickets);

    /** Returns seats to an event (cancellation / admin add-seats). */
    @Modifying
    @Query("update Event e set e.seatsAvailable = e.seatsAvailable + :seats where e.id = :id")
    int incrementSeats(@Param("id") Long id, @Param("seats") int seats);
}
