package com.rovepass.dto;

import com.rovepass.domain.Booking;
import com.rovepass.domain.BookingStatus;

import java.util.Date;

public record BookingResponse(Integer id, Date bookingDate, BookingStatus status,
                              Integer eventId, String eventTitle, String seatNumber) {

    public static BookingResponse from(Booking booking) {
        if (booking.getTicket() == null) {
            return new BookingResponse(booking.getId(), booking.getBookingDate(),
                    booking.getStatus(), null, null, null);
        }
        return new BookingResponse(booking.getId(), booking.getBookingDate(), booking.getStatus(),
                booking.getTicket().getEvent().getId(), booking.getTicket().getEvent().getTitle(),
                booking.getTicket().getSeatNumber());
    }
}
