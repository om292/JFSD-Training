package com.example.workflow.model;

import java.time.Instant;

public class SlaInfo {
    private Integer targetHours;
    private Instant dueAt;
    private boolean breached;

    public SlaInfo() {
    }

    public SlaInfo(Integer targetHours, Instant dueAt, boolean breached) {
        this.targetHours = targetHours;
        this.dueAt = dueAt;
        this.breached = breached;
    }

    public Integer getTargetHours() { return targetHours; }
    public void setTargetHours(Integer targetHours) { this.targetHours = targetHours; }

    public Instant getDueAt() { return dueAt; }
    public void setDueAt(Instant dueAt) { this.dueAt = dueAt; }

    public boolean isBreached() { return breached; }
    public void setBreached(boolean breached) { this.breached = breached; }
}
