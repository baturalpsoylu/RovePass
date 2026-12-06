package com.rovepass.dto;

import com.rovepass.domain.Event;
import com.rovepass.domain.EventStatus;

import java.util.Date;

public record EventDetail(Integer id, String title, Date startTime, Double ticketPrice,
                          EventStatus status, Integer venueId, String venueName, String city,
                          long remainingCapacity) {

    public static EventDetail from(Event event, long remainingCapacity) {
        return new EventDetail(event.getId(), event.getTitle(), event.getStartTime(),
                event.getTicketPrice(), event.getStatus(), event.getVenue().getId(),
                event.getVenue().getName(), event.getVenue().getCity(), remainingCapacity);
    }
}
