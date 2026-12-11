package com.example.workflow.dto.request;

import jakarta.validation.constraints.NotBlank;

public class ReviewDecisionRequestDto {

    @NotBlank(message = "Reviewer/Admin actor ID is required")
    private String actorId;

    private String decisionComment;

    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }

    public String getDecisionComment() { return decisionComment; }
    public void setDecisionComment(String decisionComment) { this.decisionComment = decisionComment; }
}
