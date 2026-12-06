package com.rovepass.service;

import com.rovepass.domain.Booking;
import com.rovepass.domain.BookingStatus;
import com.rovepass.domain.Event;
import com.rovepass.domain.EventStatus;
import com.rovepass.domain.Role;
import com.rovepass.domain.Ticket;
import com.rovepass.domain.User;
import com.rovepass.exception.ConflictException;
import com.rovepass.exception.ForbiddenException;
import com.rovepass.exception.ResourceNotFoundException;
import com.rovepass.repository.BookingRepository;
import com.rovepass.repository.EventRepository;
import com.rovepass.repository.TicketRepository;
import com.rovepass.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    @Transactional
    public List<Booking> book(Integer eventId, String username, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " not found"));
        if (!event.getStartTime().after(new Date())) {
            throw new ConflictException("Event " + eventId + " has already started");
        }
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User " + username + " not found"));
        List<Ticket> freeTickets = ticketRepository.findFreeByEventId(eventId, PageRequest.of(0, quantity));
        if (freeTickets.size() < quantity) {
            throw new ConflictException("Not enough free tickets for event " + eventId);
        }
        List<Booking> bookings = new ArrayList<>();
        for (Ticket ticket : freeTickets) {
            Booking booking = new Booking();
            booking.setBookingDate(new Date());
            booking.setStatus(BookingStatus.CONFIRMED);
            booking.setUser(user);
            booking.setTicket(ticket);
            bookings.add(booking);
        }
        List<Booking> saved;
        try {
            saved = bookingRepository.saveAllAndFlush(bookings);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Tickets were just booked by someone else, please try again");
        }
        if (ticketRepository.countFreeByEventId(eventId) == 0) {
            event.setStatus(EventStatus.SOLD_OUT);
            eventRepository.save(event);
        }
        log.info("User {} booked {} tickets for event {}", username, quantity, eventId);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Booking> getActiveBookings(String username) {
        if (userRepository.findByUsername(username).isEmpty()) {
            throw new ResourceNotFoundException("User " + username + " not found");
        }
        return bookingRepository.findByUserUsernameAndStatus(username, BookingStatus.CONFIRMED);
    }

    @Transactional(readOnly = true)
    public Booking getConfirmedBooking(Integer bookingId, String requesterUsername) {
        Booking booking = loadAuthorizedBooking(bookingId, requesterUsername);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("Booking " + bookingId + " is cancelled");
        }
        return booking;
    }

    @Transactional
    public void cancel(Integer bookingId, String requesterUsername) {
        Booking booking = loadAuthorizedBooking(bookingId, requesterUsername);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("Booking " + bookingId + " is already cancelled");
        }
        Event event = booking.getTicket().getEvent();
        booking.setTicket(null);
        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.saveAndFlush(booking);
        if (event.getStatus() == EventStatus.SOLD_OUT) {
            event.setStatus(EventStatus.AVAILABLE);
            eventRepository.save(event);
        }
        log.info("Booking {} cancelled by {}", bookingId, requesterUsername);
    }

    private Booking loadAuthorizedBooking(Integer bookingId, String requesterUsername) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking " + bookingId + " not found"));
        User requester = userRepository.findByUsername(requesterUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User " + requesterUsername + " not found"));
        boolean owner = booking.getUser().getUsername().equals(requesterUsername);
        if (!owner && requester.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Booking " + bookingId + " belongs to another user");
        }
        return booking;
    }
}
