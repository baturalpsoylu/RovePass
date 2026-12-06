package com.rovepass.repository;

import com.rovepass.domain.Venue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VenueRepository extends JpaRepository<Venue, Integer> {
    @Query("select v from Venue v left join fetch v.events where v.id = :id")
    Optional<Venue> findByIdWithEvents(@Param("id") Integer id);
}
