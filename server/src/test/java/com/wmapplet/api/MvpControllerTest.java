package com.wmapplet.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class MvpControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void catalogEndpointIsAvailable() throws Exception {
        mockMvc.perform(get("/api/v1/catalog/merchants"))
                .andExpect(status().isOk());
    }

    @Test
    void ordersRequireLoginAndLoginReturnsBearerToken() throws Exception {
        mockMvc.perform(get("/api/v1/operations/dashboard"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON)
                        .content("{\"username\":\"demo-platform\",\"password\":\"demo123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
