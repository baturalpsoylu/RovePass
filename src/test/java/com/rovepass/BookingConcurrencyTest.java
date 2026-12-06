package com.rovepass;

import com.rovepass.domain.Booking;
import com.rovepass.domain.BookingStatus;
import com.rovepass.domain.Ticket;
import com.rovepass.domain.User;
import com.rovepass.repository.BookingRepository;
import com.rovepass.repository.TicketRepository;
import com.rovepass.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

class BookingConcurrencyTest extends ApiTestBase {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void twoUsersRacingForTheLastSeatGetOneCreatedAndOneConflict() throws Exception {
        int eventId = createEvent(1);
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        List<Callable<Integer>> attempts = new ArrayList<>();
        attempts.add(() -> raceForSeat(barrier, eventId, "alice", alice()));
        attempts.add(() -> raceForSeat(barrier, eventId, "bob", bob()));

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> future : executor.invokeAll(attempts)) {
            statuses.add(future.get());
        }
        executor.shutdown();

        assertEquals(1, statuses.stream().filter(code -> code == 201).count());
        assertEquals(1, statuses.stream().filter(code -> code == 409).count());
        mockMvc.perform(get("/events/" + eventId))
                .andExpect(jsonPath("$.remainingCapacity").value(0))
                .andExpect(jsonPath("$.status").value("SOLD_OUT"));
    }

    @Test
    void databaseRejectsTwoBookingsOnTheSameTicket() throws Exception {
        int eventId = createEvent(1);
        Ticket ticket = ticketRepository.findFreeByEventId(eventId,
                org.springframework.data.domain.PageRequest.of(0, 1)).get(0);
        User alice = userRepository.findByUsername("alice").orElseThrow();
        User bob = userRepository.findByUsername("bob").orElseThrow();

        bookingRepository.saveAndFlush(confirmedBooking(alice, ticket));

        assertThrows(DataIntegrityViolationException.class,
                () -> bookingRepository.saveAndFlush(confirmedBooking(bob, ticket)));
    }

    private Booking confirmedBooking(User user, Ticket ticket) {
        Booking booking = new Booking();
        booking.setBookingDate(new Date());
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setUser(user);
        booking.setTicket(ticket);
        return booking;
    }

    private int raceForSeat(CyclicBarrier barrier, int eventId, String username, String authorization)
            throws Exception {
        barrier.await();
        return mockMvc.perform(post("/bookings/" + eventId + "/" + username)
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andReturn().getResponse().getStatus();
    }
}
