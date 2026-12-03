package com.shopsphere.backend.dto;

import com.shopsphere.backend.entity.Alert;
import com.shopsphere.backend.entity.AlertStatus;

import java.time.Instant;

// What the API shows for one alert (a DTO: the API's view, separate from the database object)
public record AlertResponse(
        Long id,
        String ruleCode,
        String severity,
        Long customerId,
        Long orderId,
        String details,
        AlertStatus status,
        Instant createdAt,
        String reviewedBy,
        Instant reviewedAt,
        String reviewNote) {

    public static AlertResponse from(Alert a) {
        return new AlertResponse(
                a.getId(),
                a.getRuleCode(),
                a.getSeverity(),
                a.getCustomerId(),
                a.getOrderId(),
                a.getDetails(),
                a.getStatus(),
                a.getCreatedAt(),
                a.getReviewedBy(),
                a.getReviewedAt(),
                a.getReviewNote());
    }
}
