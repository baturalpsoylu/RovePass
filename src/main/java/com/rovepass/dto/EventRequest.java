package com.rovepass.dto;

import java.util.Date;

public record EventRequest(String title, Date startTime, Double ticketPrice, Integer venueId) {
}
