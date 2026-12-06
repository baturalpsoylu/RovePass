package com.rovepass.dto;

import com.rovepass.domain.Event;
import com.rovepass.domain.EventStatus;

import java.util.Date;

public record EventSummary(Integer id, String title, Date startTime, Double ticketPrice,
                           EventStatus status, Integer venueId, String city) {

    public static EventSummary from(Event event) {
        return new EventSummary(event.getId(), event.getTitle(), event.getStartTime(),
                event.getTicketPrice(), event.getStatus(), event.getVenue().getId(),
                event.getVenue().getCity());
    }
}
