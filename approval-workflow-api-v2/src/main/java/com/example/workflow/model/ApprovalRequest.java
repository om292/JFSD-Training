package com.example.workflow.model;

import com.example.workflow.enums.RequestCategory;
import com.example.workflow.enums.RequestPriority;
import com.example.workflow.enums.RequestStatus;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "requests")
public class ApprovalRequest {

    @Id
    private String id;

    @Indexed(unique = true)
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

    private List<HistoryEntry> history = new ArrayList<>();
    private boolean deleted = false;

    private Instant submittedAt;
    private Instant createdAt;
    private Instant updatedAt;

    public ApprovalRequest() {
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

    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }

    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
