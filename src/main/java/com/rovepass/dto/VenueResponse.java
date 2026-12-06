package com.rovepass.dto;

import com.rovepass.domain.Venue;

import java.util.List;

public record VenueResponse(Integer id, String name, String city, Integer capacity,
                            List<EventSummary> events) {

    public static VenueResponse from(Venue venue) {
        List<EventSummary> events = venue.getEvents().stream().map(EventSummary::from).toList();
        return new VenueResponse(venue.getId(), venue.getName(), venue.getCity(),
                venue.getCapacity(), events);
    }
}
