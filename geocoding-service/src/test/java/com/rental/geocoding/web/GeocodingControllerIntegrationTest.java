package com.rental.geocoding.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest(properties = "geocoding.nominatim.url=http://localhost:1")
@AutoConfigureMockMvc
class GeocodingControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void searchReturns503WhenNominatimUnavailable() throws Exception {
        mockMvc.perform(get("/api/geocoding/search").param("q", "Patong"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void reverseReturns503WhenNominatimUnavailable() throws Exception {
        mockMvc.perform(get("/api/geocoding/reverse").param("lat", "7.89").param("lon", "98.29"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void searchReturnsEmptyListForBlankQuery() throws Exception {
        mockMvc.perform(get("/api/geocoding/search").param("q", " "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void allowedOriginGetsCorsHeader() throws Exception {
        mockMvc.perform(get("/api/geocoding/search")
                        .param("q", " ")
                        .header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void unknownOriginIsRejected() throws Exception {
        mockMvc.perform(get("/api/geocoding/search")
                        .param("q", " ")
                        .header("Origin", "http://evil.example.com"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
