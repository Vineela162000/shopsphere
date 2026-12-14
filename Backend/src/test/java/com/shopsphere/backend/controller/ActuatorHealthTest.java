package com.shopsphere.backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// The health check must be open (no login) so monitors and Kubernetes can ping it.
@SpringBootTest
@AutoConfigureMockMvc
class ActuatorHealthTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void healthIsOpenAndUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))          // no login
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void otherActuatorUrlsStayLocked() throws Exception {
        mockMvc.perform(get("/actuator/env"))             // could show secrets, must stay locked
                .andExpect(status().isUnauthorized());
    }
}