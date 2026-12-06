package com.rovepass.service;

import com.rovepass.domain.Venue;
import com.rovepass.exception.ConflictException;
import com.rovepass.exception.ResourceNotFoundException;
import com.rovepass.repository.VenueRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class VenueService {
    private final VenueRepository venueRepository;

    @Transactional
    public Venue createVenue(Venue venue) {
        if (venue.getCapacity() == null || venue.getCapacity() < 1) {
            throw new IllegalArgumentException("Venue capacity must be at least 1");
        }
        venue.setId(null);
        Venue saved = venueRepository.save(venue);
        log.info("Created venue {}", saved.getId());
        return saved;
    }

    @Transactional(readOnly = true)
    public Venue getVenue(Integer id) {
        return venueRepository.findByIdWithEvents(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venue " + id + " not found"));
    }

    @Transactional
    public void deleteVenue(Integer id) {
        Venue venue = venueRepository.findByIdWithEvents(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venue " + id + " not found"));
        if (!venue.getEvents().isEmpty()) {
            throw new ConflictException("Venue " + id + " still has events");
        }
        venueRepository.delete(venue);
        log.info("Deleted venue {}", id);
    }
}
