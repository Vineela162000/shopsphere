package com.shopsphere.backend.controller;

import com.shopsphere.backend.dto.AlertResponse;
import com.shopsphere.backend.dto.ReviewRequest;
import com.shopsphere.backend.entity.AlertStatus;
import com.shopsphere.backend.service.AlertService;
import com.shopsphere.backend.service.SurveillanceService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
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

// The surveillance API. Only analysts may review (see SecurityConfig).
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
    @PostMapping("/surveillance/run")
    public Map<String, Integer> runRules() {
        return surveillanceService.runAllRules();
    }

    // GET /api/alerts             → all alerts, newest first
    // GET /api/alerts?status=OPEN → only open alerts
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
    // Who reviewed comes from the login token, never from what the caller typed
    @PatchMapping("/alerts/{id}/review")
    public AlertResponse review(@PathVariable Long id,
                                @Valid @RequestBody ReviewRequest request,
                                Authentication user) {
        ReviewRequest fromToken = new ReviewRequest(request.decision(), user.getName(), request.note());
        return alertService.review(id, fromToken);
    }
}