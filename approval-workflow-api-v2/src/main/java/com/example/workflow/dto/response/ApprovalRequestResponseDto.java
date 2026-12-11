package com.example.workflow.dto.response;

import com.example.workflow.enums.RequestCategory;
import com.example.workflow.enums.RequestPriority;
import com.example.workflow.enums.RequestStatus;
import com.example.workflow.model.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class ApprovalRequestResponseDto {
    private String id;
    private String requestNumber;
    private String title;
    private String description;
    private RequestCategory category;
    private RequestPriority priority;
    private RequestStatus status;
    private BigDecimal amount;
    private String currency;
    private String requesterId;
    private UserSnapshot requesterSnapshot;
    private String reviewerId;
    private UserSnapshot reviewerSnapshot;
    private SlaInfo sla;
    private Decision decision;
    private List<HistoryEntry> history;
    private Instant submittedAt;
    private Instant createdAt;
    private Instant updatedAt;

    public ApprovalRequestResponseDto() {
    }

    public static ApprovalRequestResponseDto fromEntity(ApprovalRequest req) {
        ApprovalRequestResponseDto dto = new ApprovalRequestResponseDto();
        dto.setId(req.getId());
        dto.setRequestNumber(req.getRequestNumber());
        dto.setTitle(req.getTitle());
        dto.setDescription(req.getDescription());
        dto.setCategory(req.getCategory());
        dto.setPriority(req.getPriority());
        dto.setStatus(req.getStatus());
        dto.setAmount(req.getAmount());
        dto.setCurrency(req.getCurrency());
        dto.setRequesterId(req.getRequesterId());
        dto.setRequesterSnapshot(req.getRequesterSnapshot());
        dto.setReviewerId(req.getReviewerId());
        dto.setReviewerSnapshot(req.getReviewerSnapshot());
        dto.setSla(req.getSla());
        dto.setDecision(req.getDecision());
        dto.setHistory(req.getHistory());
        dto.setSubmittedAt(req.getSubmittedAt());
        dto.setCreatedAt(req.getCreatedAt());
        dto.setUpdatedAt(req.getUpdatedAt());
        return dto;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getRequestNumber() { return requestNumber; }
    public void setRequestNumber(String requestNumber) { this.requestNumber = requestNumber; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public RequestCategory getCategory() { return category; }
    public void setCategory(RequestCategory category) { this.category = category; }

    public RequestPriority getPriority() { return priority; }
    public void setPriority(RequestPriority priority) { this.priority = priority; }

    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getRequesterId() { return requesterId; }
    public void setRequesterId(String requesterId) { this.requesterId = requesterId; }

    public UserSnapshot getRequesterSnapshot() { return requesterSnapshot; }
    public void setRequesterSnapshot(UserSnapshot requesterSnapshot) { this.requesterSnapshot = requesterSnapshot; }

    public String getReviewerId() { return reviewerId; }
    public void setReviewerId(String reviewerId) { this.reviewerId = reviewerId; }

    public UserSnapshot getReviewerSnapshot() { return reviewerSnapshot; }
    public void setReviewerSnapshot(UserSnapshot reviewerSnapshot) { this.reviewerSnapshot = reviewerSnapshot; }

    public SlaInfo getSla() { return sla; }
    public void setSla(SlaInfo sla) { this.sla = sla; }

    public Decision getDecision() { return decision; }
    public void setDecision(Decision decision) { this.decision = decision; }

    public List<HistoryEntry> getHistory() { return history; }
    public void setHistory(List<HistoryEntry> history) { this.history = history; }

    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
