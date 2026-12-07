package com.rovepass;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BookingFlowTest extends ApiTestBase {

    @Test
    void bookingLastSeatSoldsOutAndCancelRestoresIt() throws Exception {
        int eventId = createEvent(2);

        mockMvc.perform(get("/events/" + eventId))
                .andExpect(jsonPath("$.remainingCapacity").value(2))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        String first = bookOne(eventId, "alice", alice());
        int firstBookingId = JsonPath.read(first, "$[0].id");

        mockMvc.perform(get("/events/" + eventId))
                .andExpect(jsonPath("$.remainingCapacity").value(1))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        bookOne(eventId, "bob", bob());

        mockMvc.perform(get("/events/" + eventId))
                .andExpect(jsonPath("$.remainingCapacity").value(0))
                .andExpect(jsonPath("$.status").value("SOLD_OUT"));

        mockMvc.perform(post("/bookings/" + eventId + "/alice")
                        .header("Authorization", alice())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/bookings/" + firstBookingId).header("Authorization", alice()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/events/" + eventId))
                .andExpect(jsonPath("$.remainingCapacity").value(1))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        mockMvc.perform(delete("/bookings/" + firstBookingId).header("Authorization", alice()))
                .andExpect(status().isConflict());
    }

    @Test
    void receiptIsXmlForOwnerAndForbiddenForAnotherUser() throws Exception {
        int eventId = createEvent(2);
        int bookingId = JsonPath.read(bookOne(eventId, "alice", alice()), "$[0].id");

        mockMvc.perform(get("/bookings/" + bookingId + "/receipt").header("Authorization", alice()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(content().string(containsString("<username>alice</username>")));

        mockMvc.perform(get("/bookings/" + bookingId + "/receipt").header("Authorization", bob()))
                .andExpect(status().isForbidden());
    }
}
