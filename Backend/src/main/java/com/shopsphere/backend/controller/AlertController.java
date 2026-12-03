package com.shopsphere.backend.controller;

import com.shopsphere.backend.dto.AlertResponse;
import com.shopsphere.backend.dto.ReviewRequest;
import com.shopsphere.backend.entity.AlertStatus;
import com.shopsphere.backend.service.AlertService;
import com.shopsphere.backend.service.SurveillanceService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// The surveillance API. (Later: only users with a REVIEWER role may call it.)
@RestController
@RequestMapping("/api")
public class AlertController {

    private final SurveillanceService surveillanceService;
    private final AlertService alertService;

    public AlertController(SurveillanceService surveillanceService, AlertService alertService) {
        this.surveillanceService = surveillanceService;
        this.alertService = alertService;
    }

    // POST /api/surveillance/run → runs all rules, returns new alerts per rule
    // Example reply: { "BIG_ORDER": 2, "RAPID_ORDERS": 1, ... }
    @PostMapping("/surveillance/run")
    public Map<String, Integer> runRules() {
        return surveillanceService.runAllRules();
    }

    // GET /api/alerts             → all alerts, newest first
    // GET /api/alerts?status=OPEN → only open alerts (the reviewer's to-do list)
    @GetMapping("/alerts")
    public List<AlertResponse> getAlerts(@RequestParam(required = false) AlertStatus status) {
        return alertService.getAlerts(status);
    }

    // GET /api/alerts/3 → one alert
    @GetMapping("/alerts/{id}")
    public AlertResponse getAlert(@PathVariable Long id) {
        return alertService.getAlert(id);
    }

    // PATCH /api/alerts/3/review → reviewer records a decision
    // PATCH = change part of something (only the review fields), not replace the whole alert
    @PatchMapping("/alerts/{id}/review")
    public AlertResponse review(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        return alertService.review(id, request);
    }
}
