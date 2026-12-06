package com.rovepass;

import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EventSearchTest extends ApiTestBase {

    @Test
    void sortByCityIsAccepted() throws Exception {
        mockMvc.perform(get("/events").param("sort", "city").param("direction", "asc"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Total-Count"))
                .andExpect(jsonPath("$[0].city").value("Ankara"));
    }

    @Test
    void sortByUnknownKeyReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/events").param("sort", "password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void cityFilterReturnsOnlyThatCity() throws Exception {
        mockMvc.perform(get("/events").param("city", "Izmir"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[*].title", hasItem("Classical Evening")));
    }
}
