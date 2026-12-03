package com.shopsphere.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// The JSON a reviewer sends, e.g.
// { "decision": "CLOSED", "reviewer": "vineela", "note": "Customer confirmed a wedding purchase" }
public record ReviewRequest(

        @NotNull(message = "decision is required: ESCALATED or CLOSED")
        ReviewDecision decision,

        @NotBlank(message = "reviewer is required")
        @Size(max = 100, message = "reviewer must be at most 100 characters")
        String reviewer,

        // Compliance rule: every decision needs a reason
        @NotBlank(message = "note is required: explain your decision")
        @Size(max = 1000, message = "note must be at most 1000 characters")
        String note) {
}
