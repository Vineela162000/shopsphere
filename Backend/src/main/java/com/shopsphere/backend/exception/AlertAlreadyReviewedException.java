package com.shopsphere.backend.exception;

import com.shopsphere.backend.entity.AlertStatus;

// An alert is reviewed once. Changing a decision silently would break the audit trail.
public class AlertAlreadyReviewedException extends RuntimeException {

    public AlertAlreadyReviewedException(Long id, AlertStatus status) {
        super("Alert " + id + " was already reviewed (status: " + status + ")");
    }
}
