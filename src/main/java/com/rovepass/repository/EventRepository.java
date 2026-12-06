package com.rovepass.repository;

import com.rovepass.domain.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Integer> {
    @Query("select e from Event e join fetch e.venue where e.id = :id")
    Optional<Event> findByIdWithVenue(@Param("id") Integer id);

    @Query(value = "select e from Event e join fetch e.venue v " +
            "where e.startTime > :now " +
            "and (cast(:city as string) is null or v.city = :city) " +
            "and (cast(:fromDate as timestamp) is null or e.startTime >= :fromDate) " +
            "and (cast(:toDate as timestamp) is null or e.startTime <= :toDate) " +
            "and (cast(:maxPrice as double) is null or e.ticketPrice <= :maxPrice)",
            countQuery = "select count(e) from Event e join e.venue v " +
                    "where e.startTime > :now " +
                    "and (cast(:city as string) is null or v.city = :city) " +
                    "and (cast(:fromDate as timestamp) is null or e.startTime >= :fromDate) " +
                    "and (cast(:toDate as timestamp) is null or e.startTime <= :toDate) " +
                    "and (cast(:maxPrice as double) is null or e.ticketPrice <= :maxPrice)")
    Page<Event> searchUpcoming(@Param("now") Date now,
                               @Param("city") String city,
                               @Param("fromDate") Date fromDate,
                               @Param("toDate") Date toDate,
                               @Param("maxPrice") Double maxPrice,
                               Pageable pageable);
}
