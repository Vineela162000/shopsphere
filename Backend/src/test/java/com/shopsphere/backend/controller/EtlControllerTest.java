package com.shopsphere.backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional   // every change is rolled back after each test
@WithMockUser(username = "vineela", roles = "ANALYST")   // fake badge so the guard lets the test in
class EtlControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void etlLoadsEveryOrderAndAllChecksPass() throws Exception {
        long rawOrders = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders", Long.class);

        mockMvc.perform(post("/api/etl/daily-sales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PASSED"))
                .andExpect(jsonPath("$.countCheck")
                        .value("PASSED (raw " + rawOrders + ", report " + rawOrders + ")"));
    }

    @Test
    void anExtraDayInTheReportIsCaught() throws Exception {
        // Bad data: a fake day with 5 orders that don't exist in the raw table
        jdbcTemplate.update("""
                INSERT INTO daily_sales (sales_date, total_orders, paid_orders, failed_orders, refunded_orders, paid_amount)
                VALUES ('2000-01-01', 5, 5, 0, 0, 100)""");

        mockMvc.perform(post("/api/etl/daily-sales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.countCheck").value(startsWith("FAILED")))
                .andExpect(jsonPath("$.amountCheck").value(startsWith("FAILED")));
    }
}