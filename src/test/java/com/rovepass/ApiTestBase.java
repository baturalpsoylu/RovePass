package com.rovepass;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestBase {

    @Autowired
    protected MockMvc mockMvc;

    protected String basic(String username, String password) {
        String token = username + ":" + password;
        return "Basic " + Base64.getEncoder().encodeToString(token.getBytes());
    }

    protected String admin() {
        return basic("admin", "admin123");
    }

    protected String alice() {
        return basic("alice", "user123");
    }

    protected String bob() {
        return basic("bob", "user123");
    }

    protected int createEvent(int capacity) throws Exception {
        String venueBody = "{\"name\":\"Test Hall\",\"city\":\"Bursa\",\"capacity\":" + capacity + "}";
        String venueResponse = mockMvc.perform(post("/venues")
                        .header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(venueBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int venueId = JsonPath.read(venueResponse, "$.id");
        String start = Instant.now().plus(10, ChronoUnit.DAYS).toString();
        String eventBody = "{\"title\":\"Test Event\",\"startTime\":\"" + start
                + "\",\"ticketPrice\":10.0,\"venueId\":" + venueId + "}";
        String eventResponse = mockMvc.perform(post("/events")
                        .header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(eventResponse, "$.id");
    }

    protected String bookOne(int eventId, String username, String authorization) throws Exception {
        return mockMvc.perform(post("/bookings/" + eventId + "/" + username)
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }
}
