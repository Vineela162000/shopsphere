package com.shopsphere.backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(username = "vineela", roles = "ANALYST")   // fake badge so the guard lets the test in
class OrderEventControllerTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void publishesAnOrderToKafka() throws Exception {
        mockMvc.perform(post("/api/orders/{orderId}/publish", 2001))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(containsString("\"orderId\":2001")));
    }
}