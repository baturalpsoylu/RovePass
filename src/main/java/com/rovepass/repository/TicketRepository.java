package com.rovepass.repository;

import com.rovepass.domain.Ticket;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Integer> {
    @Query("select count(t) from Ticket t where t.event.id = :eventId " +
            "and not exists (select b.id from Booking b where b.ticket = t)")
    long countFreeByEventId(@Param("eventId") Integer eventId);

    @Query("select t from Ticket t where t.event.id = :eventId " +
            "and not exists (select b.id from Booking b where b.ticket = t) " +
            "order by t.id")
    List<Ticket> findFreeByEventId(@Param("eventId") Integer eventId, Pageable pageable);
}
