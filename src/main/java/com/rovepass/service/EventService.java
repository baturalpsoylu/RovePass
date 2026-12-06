package com.rovepass.service;

import com.rovepass.domain.Event;
import com.rovepass.domain.EventStatus;
import com.rovepass.domain.Ticket;
import com.rovepass.domain.Venue;
import com.rovepass.exception.ConflictException;
import com.rovepass.exception.ResourceNotFoundException;
import com.rovepass.repository.BookingRepository;
import com.rovepass.repository.EventRepository;
import com.rovepass.repository.TicketRepository;
import com.rovepass.repository.VenueRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventService {
    private static final Map<String, String> SORT_FIELDS = Map.of(
            "startTime", "startTime",
            "ticketPrice", "ticketPrice",
            "title", "title",
            "city", "venue.city");

    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;
    private final TicketRepository ticketRepository;
    private final BookingRepository bookingRepository;

    @Transactional
    public Event createEvent(Event event, Integer venueId) {
        if (event.getTitle() == null || event.getTitle().isBlank()) {
            throw new IllegalArgumentException("Event title is required");
        }
        if (event.getStartTime() == null) {
            throw new IllegalArgumentException("Event start time is required");
        }
        if (event.getTicketPrice() == null || event.getTicketPrice() < 0) {
            throw new IllegalArgumentException("Ticket price must not be negative");
        }
        Venue venue = venueRepository.findById(venueId)
                .orElseThrow(() -> new ResourceNotFoundException("Venue " + venueId + " not found"));
        event.setId(null);
        event.setVenue(venue);
        event.setStatus(EventStatus.AVAILABLE);
        for (int seat = 1; seat <= venue.getCapacity(); seat++) {
            Ticket ticket = new Ticket();
            ticket.setSeatNumber(String.valueOf(seat));
            ticket.setEvent(event);
            event.getTickets().add(ticket);
        }
        Event saved = eventRepository.save(event);
        log.info("Created event {} with {} tickets", saved.getId(), venue.getCapacity());
        return saved;
    }

    @Transactional(readOnly = true)
    public Event getEvent(Integer id) {
        return eventRepository.findByIdWithVenue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public long getRemainingCapacity(Integer eventId) {
        return ticketRepository.countFreeByEventId(eventId);
    }

    @Transactional(readOnly = true)
    public Page<Event> searchEvents(String city, Date fromDate, Date toDate, Double maxPrice,
                                    int page, int size, String sortBy, String direction) {
        String sortField = SORT_FIELDS.get(sortBy);
        if (sortField == null) {
            throw new IllegalArgumentException("Invalid sort field: " + sortBy);
        }
        if (!direction.equalsIgnoreCase("asc") && !direction.equalsIgnoreCase("desc")) {
            throw new IllegalArgumentException("Invalid sort direction: " + direction);
        }
        if (page < 0 || size < 1) {
            throw new IllegalArgumentException("Invalid page or size");
        }
        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortField);
        Pageable pageable = PageRequest.of(page, size, sort);
        return eventRepository.searchUpcoming(new Date(), city, fromDate, toDate, maxPrice, pageable);
    }

    @Transactional
    public void deleteEvent(Integer id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + id + " not found"));
        if (bookingRepository.countByEventId(id) > 0) {
            throw new ConflictException("Event " + id + " still has bookings");
        }
        eventRepository.delete(event);
        log.info("Deleted event {}", id);
    }
}
