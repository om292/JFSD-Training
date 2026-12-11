package com.example.workflow.dto.request;

import jakarta.validation.constraints.NotBlank;

public class SubmitApprovalRequestDto {

    @NotBlank(message = "Actor ID is required")
    private String actorId;

    private String reviewerId;
    private String comment;

    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }

    public String getReviewerId() { return reviewerId; }
    public void setReviewerId(String reviewerId) { this.reviewerId = reviewerId; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
