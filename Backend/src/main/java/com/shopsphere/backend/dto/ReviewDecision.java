package com.shopsphere.backend.dto;

import com.shopsphere.backend.entity.AlertStatus;

// The only two decisions a reviewer can make. "OPEN" is not allowed here,
// so nobody can "un-review" an alert through the API.
public enum ReviewDecision {
    ESCALATED,
    CLOSED;

    public AlertStatus toStatus() {
        return AlertStatus.valueOf(name());   // ESCALATED → AlertStatus.ESCALATED
    }
}
