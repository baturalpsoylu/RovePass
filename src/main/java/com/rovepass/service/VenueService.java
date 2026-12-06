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
        validate(venue.getName(), venue.getCity(), venue.getCapacity());
        venue.setId(null);
        Venue saved = venueRepository.save(venue);
        log.info("Created venue {}", saved.getId());
        return saved;
    }

    @Transactional
    public Venue updateVenue(Integer id, String name, String city, Integer capacity) {
        validate(name, city, capacity);
        Venue venue = venueRepository.findByIdWithEvents(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venue " + id + " not found"));
        if (!venue.getCapacity().equals(capacity) && !venue.getEvents().isEmpty()) {
            throw new ConflictException("Venue " + id + " has events, capacity cannot change");
        }
        venue.setName(name);
        venue.setCity(city);
        venue.setCapacity(capacity);
        log.info("Updated venue {}", id);
        return venue;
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

    private void validate(String name, String city, Integer capacity) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Venue name is required");
        }
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("Venue city is required");
        }
        if (capacity == null || capacity < 1) {
            throw new IllegalArgumentException("Venue capacity must be at least 1");
        }
    }
}
