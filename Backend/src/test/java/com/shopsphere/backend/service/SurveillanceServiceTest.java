package com.shopsphere.backend.service;

import com.shopsphere.backend.dto.AlertResponse;
import com.shopsphere.backend.dto.ReviewDecision;
import com.shopsphere.backend.dto.ReviewRequest;
import com.shopsphere.backend.entity.AlertStatus;
import com.shopsphere.backend.exception.AlertAlreadyReviewedException;
import com.shopsphere.backend.repository.AlertRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Integration test: real Spring app + real Postgres with the V5 sample data.
// @Transactional: everything a test changes is rolled back afterwards, so the database stays clean.
@SpringBootTest
@Transactional
class SurveillanceServiceTest {

    @Autowired private SurveillanceService surveillanceService;
    @Autowired private AlertService alertService;
    @Autowired private AlertRepository alertRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void rulesCatchTheFourHiddenPatterns() {
        surveillanceService.runAllRules();

        // "RULE:customer" for every alert, e.g. "BIG_ORDER:42"
        Set<String> found = alertRepository.findAll().stream()
                .map(a -> a.getRuleCode() + ":" + a.getCustomerId())
                .collect(Collectors.toSet());

        assertThat(found).contains(
                "BIG_ORDER:42",
                "RAPID_ORDERS:77",
                "FAILED_PAYMENTS:150",
                "NEW_ACCOUNT_NIGHT:199");
    }

    @Test
    void runningTheRulesTwiceCreatesNoDuplicates() {
        surveillanceService.runAllRules();
        long alertsAfterFirstRun = alertRepository.count();

        Map<String, Integer> secondRun = surveillanceService.runAllRules();

        assertThat(alertRepository.count()).isEqualTo(alertsAfterFirstRun);
        assertThat(secondRun.values()).allMatch(created -> created == 0);
    }

    @Test
    void anAlertCanBeReviewedOnlyOnce() {
        surveillanceService.runAllRules();
        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM alerts WHERE rule_code = 'BIG_ORDER' AND customer_id = 42", Long.class);
        // Make sure it starts OPEN, even if someone already reviewed it on this database
        jdbcTemplate.update("""
                UPDATE alerts SET status = 'OPEN', reviewed_by = NULL, reviewed_at = NULL, review_note = NULL
                WHERE id = ?""", id);

        AlertResponse reviewed = alertService.review(id,
                new ReviewRequest(ReviewDecision.ESCALATED, "tester", "Far above normal spending"));

        assertThat(reviewed.status()).isEqualTo(AlertStatus.ESCALATED);
        assertThat(reviewed.reviewedBy()).isEqualTo("tester");
        assertThat(reviewed.reviewedAt()).isNotNull();

        // A second decision on the same alert must be refused (409)
        assertThatThrownBy(() -> alertService.review(id,
                new ReviewRequest(ReviewDecision.CLOSED, "someone else", "Changing my mind")))
                .isInstanceOf(AlertAlreadyReviewedException.class);
    }
}
