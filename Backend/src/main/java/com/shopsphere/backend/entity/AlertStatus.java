package com.shopsphere.backend.entity;

// The life of an alert: it starts OPEN, then a reviewer either escalates it or closes it
public enum AlertStatus {
    OPEN,        // new, nobody has looked at it yet
    ESCALATED,   // reviewer thinks it's suspicious: send it to compliance
    CLOSED       // reviewer checked it: nothing wrong
}
