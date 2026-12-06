package com.rovepass.repository;

import com.rovepass.domain.Booking;
import com.rovepass.domain.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Integer> {
    @Query("select b from Booking b " +
            "left join fetch b.ticket t " +
            "left join fetch t.event e " +
            "left join fetch e.venue " +
            "where b.user.username = :username and b.status = :status " +
            "order by b.bookingDate desc")
    List<Booking> findByUserUsernameAndStatus(@Param("username") String username,
                                              @Param("status") BookingStatus status);

    @Query("select b from Booking b " +
            "join fetch b.user " +
            "left join fetch b.ticket t " +
            "left join fetch t.event e " +
            "left join fetch e.venue " +
            "where b.id = :id")
    Optional<Booking> findByIdWithDetails(@Param("id") Integer id);

    @Query("select count(b) from Booking b where b.ticket.event.id = :eventId")
    long countByEventId(@Param("eventId") Integer eventId);
}
