package com.rovepass;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityTest extends ApiTestBase {

    @Test
    void bookingEndpointWithoutLoginReturns401() throws Exception {
        mockMvc.perform(get("/bookings/user/alice"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userCannotCreateVenue() throws Exception {
        mockMvc.perform(post("/venues")
                        .header("Authorization", alice())
                        .contentType("application/json")
                        .content("{\"name\":\"X\",\"city\":\"Y\",\"capacity\":5}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCannotCancelAnotherUsersBooking() throws Exception {
        int eventId = createEvent(2);
        int bookingId = JsonPath.read(bookOne(eventId, "alice", alice()), "$[0].id");

        mockMvc.perform(delete("/bookings/" + bookingId).header("Authorization", bob()))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/bookings/" + bookingId).header("Authorization", alice()))
                .andExpect(status().isNoContent());
    }

    @Test
    void unlistedRouteIsDenied() throws Exception {
        mockMvc.perform(get("/actuator/env").header("Authorization", admin()))
                .andExpect(status().isForbidden());
    }
}
