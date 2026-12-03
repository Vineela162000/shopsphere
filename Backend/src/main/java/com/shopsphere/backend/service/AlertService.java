package com.shopsphere.backend.service;

import com.shopsphere.backend.dto.AlertResponse;
import com.shopsphere.backend.dto.ReviewRequest;
import com.shopsphere.backend.entity.Alert;
import com.shopsphere.backend.entity.AlertStatus;
import com.shopsphere.backend.exception.AlertAlreadyReviewedException;
import com.shopsphere.backend.exception.AlertNotFoundException;
import com.shopsphere.backend.repository.AlertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// The reviewer's side: list alerts, open one, record a decision
@Service
public class AlertService {

    private final AlertRepository alertRepository;

    public AlertService(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    // status given → only that status; no status → all alerts. Newest first.
    public List<AlertResponse> getAlerts(AlertStatus status) {
        List<Alert> alerts = (status == null)
                ? alertRepository.findAllByOrderByIdDesc()
                : alertRepository.findByStatusOrderByIdDesc(status);
        return alerts.stream().map(AlertResponse::from).toList();   // Java streams: Alert → AlertResponse
    }

    public AlertResponse getAlert(Long id) {
        return AlertResponse.from(findOrThrow(id));
    }

    // @Transactional + dirty checking: we change the loaded alert, Hibernate saves it at the end
    @Transactional
    public AlertResponse review(Long id, ReviewRequest request) {
        Alert alert = findOrThrow(id);
        if (alert.getStatus() != AlertStatus.OPEN) {
            throw new AlertAlreadyReviewedException(id, alert.getStatus());   // → 409 Conflict
        }
        alert.markReviewed(request.decision().toStatus(), request.reviewer(), request.note());
        return AlertResponse.from(alert);
    }

    private Alert findOrThrow(Long id) {
        return alertRepository.findById(id)
                .orElseThrow(() -> new AlertNotFoundException(id));          // → 404 Not Found
    }
}
