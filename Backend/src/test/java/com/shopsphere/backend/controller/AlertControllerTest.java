package com.shopsphere.backend.controller;

import com.shopsphere.backend.service.SurveillanceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.test.context.support.WithMockUser;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// MockMvc test: sends fake HTTP requests to the controller (no real server, no port 8080)
// and checks the status code and the JSON, exactly like curl or Postman would.
@SpringBootTest
@AutoConfigureMockMvc   // gives us a ready-to-use MockMvc
@Transactional          // every change is rolled back after each test
@WithMockUser(username = "tester", roles = "ANALYST")   // fake badge: an analyst named "tester" is logged in
class AlertControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private SurveillanceService surveillanceService;
    @Autowired private JdbcTemplate jdbcTemplate;

    private Long bigOrderAlertId;

    // Runs before EVERY test: make sure the alerts exist and are all OPEN
    @BeforeEach
    void setUp() {
        surveillanceService.runAllRules();
        jdbcTemplate.update("""
                UPDATE alerts SET status = 'OPEN', reviewed_by = NULL, reviewed_at = NULL, review_note = NULL""");
        bigOrderAlertId = jdbcTemplate.queryForObject(
                "SELECT id FROM alerts WHERE rule_code = 'BIG_ORDER' AND customer_id = 42", Long.class);
    }

    @Test
    void runReturnsNewAlertsPerRule() throws Exception {
        mockMvc.perform(post("/api/surveillance/run"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.BIG_ORDER").value(0))           // already created in setUp → 0 new
                .andExpect(jsonPath("$.NEW_ACCOUNT_NIGHT").value(0));
    }

    @Test
    void listsOnlyOpenAlertsWhenAsked() throws Exception {
        mockMvc.perform(get("/api/alerts").param("status", "OPEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("OPEN"));
    }

    @Test
    void getsOneAlert() throws Exception {
        mockMvc.perform(get("/api/alerts/{id}", bigOrderAlertId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ruleCode").value("BIG_ORDER"))
                .andExpect(jsonPath("$.customerId").value(42));
    }

    @Test
    void unknownAlertGives404() throws Exception {
        mockMvc.perform(get("/api/alerts/{id}", 999999))
                .andExpect(status().isNotFound());
    }

    @Test
    void reviewWorksOnceThenGives409() throws Exception {
        String escalate = """
                {"decision": "ESCALATED", "note": "Far above normal spending"}""";

        mockMvc.perform(patch("/api/alerts/{id}/review", bigOrderAlertId)
                        .contentType(MediaType.APPLICATION_JSON).content(escalate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ESCALATED"))
                .andExpect(jsonPath("$.reviewedBy").value("tester"));   // name comes from the login, not the body

        // Same alert again → refused, the first decision stays in the audit trail
        mockMvc.perform(patch("/api/alerts/{id}/review", bigOrderAlertId)
                        .contentType(MediaType.APPLICATION_JSON).content(escalate))
                .andExpect(status().isConflict());
    }

    @Test
    void reviewWithoutANoteGives400() throws Exception {
        String noNote = """
                {"decision": "CLOSED", "note": ""}""";

        mockMvc.perform(patch("/api/alerts/{id}/review", bigOrderAlertId)
                        .contentType(MediaType.APPLICATION_JSON).content(noNote))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.note").exists());   // tells the reviewer what's missing
    }

    // Security check: a viewer is logged in but is NOT allowed to review → 403
    @Test
    @WithMockUser(username = "someviewer", roles = "VIEWER")
    void viewerCannotReview() throws Exception {
        mockMvc.perform(patch("/api/alerts/{id}/review", bigOrderAlertId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision": "CLOSED", "note": "Should be blocked"}"""))
                .andExpect(status().isForbidden());
    }
}