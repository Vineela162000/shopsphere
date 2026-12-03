package com.shopsphere.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

// JPA (@Entity): one Alert object = one row in the alerts table (Flyway V6)
@Entity
@Table(name = "alerts")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ---------- Written by the surveillance rules (SQL), never changed by Java ----------

    @Column(nullable = false, length = 40, updatable = false)
    private String ruleCode;              // which rule fired, e.g. BIG_ORDER

    @Column(nullable = false, updatable = false)
    private Long customerId;

    @Column(nullable = false, updatable = false)
    private Long orderId;                 // the order that triggered the alert

    @Column(nullable = false, length = 10, updatable = false)
    private String severity;              // LOW, MEDIUM or HIGH

    @Column(nullable = false, length = 500, updatable = false)
    private String details;               // plain-English reason for the reviewer

    // Set by the database (DEFAULT now()), never by Java
    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    // ---------- Changed by the reviewer (the audit trail) ----------

    @Enumerated(EnumType.STRING)          // saved as text: "OPEN", not a number
    @Column(nullable = false, length = 20)
    private AlertStatus status;

    @Column(length = 100)
    private String reviewedBy;

    private Instant reviewedAt;

    @Column(length = 1000)
    private String reviewNote;

    // The only way to change an alert: record the decision, who made it, when and why
    public void markReviewed(AlertStatus decision, String reviewer, String note) {
        this.status = decision;
        this.reviewedBy = reviewer;
        this.reviewedAt = Instant.now();
        this.reviewNote = note;
    }

    public Long getId() { return id; }
    public String getRuleCode() { return ruleCode; }
    public Long getCustomerId() { return customerId; }
    public Long getOrderId() { return orderId; }
    public String getSeverity() { return severity; }
    public String getDetails() { return details; }
    public Instant getCreatedAt() { return createdAt; }
    public AlertStatus getStatus() { return status; }
    public String getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public String getReviewNote() { return reviewNote; }
}
