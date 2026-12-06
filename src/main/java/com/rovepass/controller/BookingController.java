package com.rovepass.controller;

import com.rovepass.domain.Booking;
import com.rovepass.dto.BookingRequest;
import com.rovepass.dto.BookingResponse;
import com.rovepass.exception.ForbiddenException;
import com.rovepass.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService bookingService;

    @PostMapping("/{eventId}/{username}")
    public ResponseEntity<List<BookingResponse>> book(@PathVariable Integer eventId,
                                                      @PathVariable String username,
                                                      @RequestBody BookingRequest request,
                                                      Authentication authentication) {
        checkSameUser(username, authentication);
        List<BookingResponse> body = bookingService.book(eventId, username, request.quantity())
                .stream().map(BookingResponse::from).toList();
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @GetMapping("/user/{username}")
    public List<BookingResponse> getActiveBookings(@PathVariable String username, Authentication authentication) {
        checkSameUser(username, authentication);
        return bookingService.getActiveBookings(username).stream().map(BookingResponse::from).toList();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable Integer id, Authentication authentication) {
        bookingService.cancel(id, authentication.getName(), isAdmin(authentication));
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/{id}/receipt", produces = MediaType.APPLICATION_XML_VALUE)
    public String getReceipt(@PathVariable Integer id, Authentication authentication) {
        Booking booking = bookingService.getConfirmedBooking(id, authentication.getName(),
                isAdmin(authentication));
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<receipt>"
                + "<bookingId>" + booking.getId() + "</bookingId>"
                + "<bookingDate>" + booking.getBookingDate().toInstant() + "</bookingDate>"
                + "<username>" + escape(booking.getUser().getUsername()) + "</username>"
                + "<event>" + escape(booking.getTicket().getEvent().getTitle()) + "</event>"
                + "<startTime>" + booking.getTicket().getEvent().getStartTime().toInstant() + "</startTime>"
                + "<venue>" + escape(booking.getTicket().getEvent().getVenue().getName()) + "</venue>"
                + "<city>" + escape(booking.getTicket().getEvent().getVenue().getCity()) + "</city>"
                + "<seat>" + escape(booking.getTicket().getSeatNumber()) + "</seat>"
                + "<price>" + booking.getTicket().getEvent().getTicketPrice() + "</price>"
                + "</receipt>";
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private void checkSameUser(String username, Authentication authentication) {
        if (!authentication.getName().equals(username) && !isAdmin(authentication)) {
            throw new ForbiddenException("You can only act on your own bookings");
        }
    }

    private String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
