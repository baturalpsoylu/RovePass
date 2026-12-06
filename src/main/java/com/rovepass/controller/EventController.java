package com.rovepass.controller;

import com.rovepass.domain.Event;
import com.rovepass.dto.EventDetail;
import com.rovepass.dto.EventRequest;
import com.rovepass.dto.EventSummary;
import com.rovepass.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
public class EventController {
    private final EventService eventService;

    @GetMapping
    public ResponseEntity<List<EventSummary>> searchEvents(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Date fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Date toDate,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(defaultValue = "startTime") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        Page<Event> result = eventService.searchEvents(city, fromDate, toDate, maxPrice,
                page, limit, sort, direction);
        List<EventSummary> body = result.getContent().stream().map(EventSummary::from).toList();
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(result.getTotalElements()))
                .body(body);
    }

    @GetMapping("/{id}")
    public EventDetail getEvent(@PathVariable Integer id) {
        Event event = eventService.getEvent(id);
        return EventDetail.from(event, eventService.getRemainingCapacity(id));
    }

    @PostMapping
    public ResponseEntity<EventSummary> createEvent(@RequestBody EventRequest request) {
        if (request.venueId() == null) {
            throw new IllegalArgumentException("Venue id is required");
        }
        Event event = new Event();
        event.setTitle(request.title());
        event.setStartTime(request.startTime());
        event.setTicketPrice(request.ticketPrice());
        Event saved = eventService.createEvent(event, request.venueId());
        return ResponseEntity.created(URI.create("/events/" + saved.getId()))
                .body(EventSummary.from(saved));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEvent(@PathVariable Integer id) {
        eventService.deleteEvent(id);
        return ResponseEntity.noContent().build();
    }
}
