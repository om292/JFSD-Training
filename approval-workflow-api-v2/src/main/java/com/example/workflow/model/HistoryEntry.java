package com.example.workflow.model;

import com.example.workflow.enums.RequestStatus;

import java.time.Instant;

public class HistoryEntry {
    private String action;
    private RequestStatus fromStatus;
    private RequestStatus toStatus;
    private String actorId;
    private String actorName;
    private String comment;
    private Instant timestamp;

    public HistoryEntry() {
    }

    public HistoryEntry(String action, RequestStatus fromStatus, RequestStatus toStatus,
                        String actorId, String actorName, String comment, Instant timestamp) {
        this.action = action;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.actorId = actorId;
        this.actorName = actorName;
        this.comment = comment;
        this.timestamp = timestamp;
    }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public RequestStatus getFromStatus() { return fromStatus; }
    public void setFromStatus(RequestStatus fromStatus) { this.fromStatus = fromStatus; }

    public RequestStatus getToStatus() { return toStatus; }
    public void setToStatus(RequestStatus toStatus) { this.toStatus = toStatus; }

    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }

    public String getActorName() { return actorName; }
    public void setActorName(String actorName) { this.actorName = actorName; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
