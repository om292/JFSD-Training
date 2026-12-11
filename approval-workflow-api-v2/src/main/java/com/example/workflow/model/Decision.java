package com.example.workflow.model;

import com.example.workflow.enums.RequestStatus;

import java.time.Instant;

public class Decision {
    private RequestStatus outcome;
    private String decidedById;
    private String decidedByName;
    private String comment;
    private Instant decidedAt;

    public Decision() {
    }

    public Decision(RequestStatus outcome, String decidedById, String decidedByName, String comment, Instant decidedAt) {
        this.outcome = outcome;
        this.decidedById = decidedById;
        this.decidedByName = decidedByName;
        this.comment = comment;
        this.decidedAt = decidedAt;
    }

    public RequestStatus getOutcome() { return outcome; }
    public void setOutcome(RequestStatus outcome) { this.outcome = outcome; }

    public String getDecidedById() { return decidedById; }
    public void setDecidedById(String decidedById) { this.decidedById = decidedById; }

    public String getDecidedByName() { return decidedByName; }
    public void setDecidedByName(String decidedByName) { this.decidedByName = decidedByName; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Instant getDecidedAt() { return decidedAt; }
    public void setDecidedAt(Instant decidedAt) { this.decidedAt = decidedAt; }
}
