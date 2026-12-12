package com.shopsphere.backend.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Same as what we did by hand in Postman: log in, get a wristband, use it.
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;

    // Read the password from config, so it isn't written in the test either
    @Value("${app.users.analyst-password}")
    private String analystPassword;

    @Test
    void loginGivesATokenThatOpensTheApi() throws Exception {
        // 1. Log in with username + password → get a token
        String response = mockMvc.perform(post("/api/auth/login").with(httpBasic("analyst", analystPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andReturn().getResponse().getContentAsString();

        String token = JsonPath.read(response, "$.token");

        // 2. Use the token (no password) → allowed in
        mockMvc.perform(get("/api/alerts").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void wrongPasswordGives401() throws Exception {
        mockMvc.perform(post("/api/auth/login").with(httpBasic("analyst", "not-the-real-one")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void noLoginGives401() throws Exception {
        mockMvc.perform(get("/api/alerts"))
                .andExpect(status().isUnauthorized());
    }
}