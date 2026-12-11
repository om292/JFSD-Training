package com.example.workflow.service;

import com.example.workflow.dto.request.CreateApprovalRequestDto;
import com.example.workflow.dto.request.ReviewDecisionRequestDto;
import com.example.workflow.dto.request.SubmitApprovalRequestDto;
import com.example.workflow.dto.request.UpdateApprovalRequestDto;
import com.example.workflow.dto.response.ApprovalRequestResponseDto;
import com.example.workflow.enums.RequestPriority;
import com.example.workflow.enums.RequestStatus;
import com.example.workflow.enums.Role;
import com.example.workflow.exception.InvalidWorkflowStateException;
import com.example.workflow.exception.ResourceNotFoundException;
import com.example.workflow.exception.UnauthorizedActionException;
import com.example.workflow.model.*;
import com.example.workflow.repository.ApprovalRequestRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class ApprovalRequestService {

    private final ApprovalRequestRepository requestRepository;
    private final UserService userService;

    public ApprovalRequestService(ApprovalRequestRepository requestRepository, UserService userService) {
        this.requestRepository = requestRepository;
        this.userService = userService;
    }

    public ApprovalRequestResponseDto createDraft(CreateApprovalRequestDto dto) {
        User requester = userService.findUserEntity(dto.getRequesterId());
        if (!requester.isActive()) {
            throw new UnauthorizedActionException("Inactive users cannot create requests");
        }

        User reviewer = null;
        if (dto.getReviewerId() != null && !dto.getReviewerId().isBlank()) {
            reviewer = validateReviewer(dto.getReviewerId(), requester.getId());
        }

        Instant now = Instant.now();
        ApprovalRequest req = new ApprovalRequest();
        req.setRequestNumber(generateRequestNumber());
        req.setTitle(dto.getTitle());
        req.setDescription(dto.getDescription());
        req.setCategory(dto.getCategory());
        req.setPriority(dto.getPriority());
        req.setStatus(RequestStatus.DRAFT);
        req.setAmount(dto.getAmount());
        req.setCurrency(dto.getCurrency() != null ? dto.getCurrency() : "USD");
        req.setRequesterId(requester.getId());
        req.setRequesterSnapshot(toSnapshot(requester));
        if (reviewer != null) {
            req.setReviewerId(reviewer.getId());
            req.setReviewerSnapshot(toSnapshot(reviewer));
        }
        req.setDeleted(false);
        req.setCreatedAt(now);
        req.setUpdatedAt(now);

        req.getHistory().add(new HistoryEntry(
                "CREATED_DRAFT",
                null,
                RequestStatus.DRAFT,
                requester.getId(),
                requester.getFullName(),
                "Draft created",
                now
        ));

        return ApprovalRequestResponseDto.fromEntity(requestRepository.save(req));
    }

    public List<ApprovalRequestResponseDto> getAllRequests(RequestStatus status) {
        List<ApprovalRequest> list = (status != null)
                ? requestRepository.findByStatusAndDeletedFalse(status)
                : requestRepository.findByDeletedFalse();
        return list.stream().map(ApprovalRequestResponseDto::fromEntity).toList();
    }

    public ApprovalRequestResponseDto getRequestById(String id) {
        return ApprovalRequestResponseDto.fromEntity(findActiveRequest(id));
    }

    public List<ApprovalRequestResponseDto> getRequestsByUser(String userId) {
        userService.findUserEntity(userId);
        return requestRepository.findByRequesterIdAndDeletedFalse(userId)
                .stream()
                .map(ApprovalRequestResponseDto::fromEntity)
                .toList();
    }

    public ApprovalRequestResponseDto updateDraft(String id, UpdateApprovalRequestDto dto) {
        ApprovalRequest req = findActiveRequest(id);
        if (req.getStatus() != RequestStatus.DRAFT) {
            throw new InvalidWorkflowStateException("Only DRAFT requests can be updated");
        }
        if (!req.getRequesterId().equals(dto.getActorId())) {
            throw new UnauthorizedActionException("Only the original requester can update this draft");
        }

        User actor = userService.findUserEntity(dto.getActorId());
        if (dto.getReviewerId() != null && !dto.getReviewerId().isBlank()) {
            User reviewer = validateReviewer(dto.getReviewerId(), req.getRequesterId());
            req.setReviewerId(reviewer.getId());
            req.setReviewerSnapshot(toSnapshot(reviewer));
        }

        Instant now = Instant.now();
        req.setTitle(dto.getTitle());
        req.setDescription(dto.getDescription());
        req.setCategory(dto.getCategory());
        req.setPriority(dto.getPriority());
        req.setAmount(dto.getAmount());
        if (dto.getCurrency() != null) {
            req.setCurrency(dto.getCurrency());
        }
        req.setUpdatedAt(now);

        req.getHistory().add(new HistoryEntry(
                "UPDATED_DRAFT",
                RequestStatus.DRAFT,
                RequestStatus.DRAFT,
                actor.getId(),
                actor.getFullName(),
                "Draft updated",
                now
        ));

        return ApprovalRequestResponseDto.fromEntity(requestRepository.save(req));
    }

    public ApprovalRequestResponseDto submitRequest(String id, SubmitApprovalRequestDto dto) {
        ApprovalRequest req = findActiveRequest(id);
        if (req.getStatus() != RequestStatus.DRAFT) {
            throw new InvalidWorkflowStateException("Only DRAFT requests can be submitted");
        }
        if (!req.getRequesterId().equals(dto.getActorId())) {
            throw new UnauthorizedActionException("Only the requester can submit this request");
        }

        User requester = userService.findUserEntity(dto.getActorId());
        if (!requester.isActive()) {
            throw new UnauthorizedActionException("Inactive user cannot submit requests");
        }

        if (dto.getReviewerId() != null && !dto.getReviewerId().isBlank()) {
            User reviewer = validateReviewer(dto.getReviewerId(), requester.getId());
            req.setReviewerId(reviewer.getId());
            req.setReviewerSnapshot(toSnapshot(reviewer));
        }

        Instant now = Instant.now();
        int targetHours = resolveSlaHours(req.getPriority());
        req.setSla(new SlaInfo(targetHours, now.plus(targetHours, ChronoUnit.HOURS), false));

        req.setStatus(RequestStatus.SUBMITTED);
        req.setSubmittedAt(now);
        req.setUpdatedAt(now);

        req.getHistory().add(new HistoryEntry(
                "SUBMITTED",
                RequestStatus.DRAFT,
                RequestStatus.SUBMITTED,
                requester.getId(),
                requester.getFullName(),
                dto.getComment() != null ? dto.getComment() : "Request submitted for approval",
                now
        ));

        return ApprovalRequestResponseDto.fromEntity(requestRepository.save(req));
    }

    public ApprovalRequestResponseDto approveRequest(String id, ReviewDecisionRequestDto dto) {
        return decideRequest(id, dto, RequestStatus.APPROVED);
    }

    public ApprovalRequestResponseDto rejectRequest(String id, ReviewDecisionRequestDto dto) {
        if (dto.getDecisionComment() == null || dto.getDecisionComment().isBlank()) {
            throw new InvalidWorkflowStateException("A decision comment is required when rejecting a request");
        }
        return decideRequest(id, dto, RequestStatus.REJECTED);
    }

    public void softDeleteRequest(String id, String actorId) {
        ApprovalRequest req = findActiveRequest(id);
        User actor = userService.findUserEntity(actorId);
        boolean isOwner = req.getRequesterId().equals(actor.getId());
        boolean isAdmin = actor.getRole() == Role.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new UnauthorizedActionException("Only the requester or an ADMIN can delete this request");
        }

        Instant now = Instant.now();
        req.setDeleted(true);
        req.setUpdatedAt(now);
        req.getHistory().add(new HistoryEntry(
                "SOFT_DELETED",
                req.getStatus(),
                req.getStatus(),
                actor.getId(),
                actor.getFullName(),
                "Request soft deleted",
                now
        ));

        requestRepository.save(req);
    }

    private ApprovalRequestResponseDto decideRequest(String id, ReviewDecisionRequestDto dto, RequestStatus targetStatus) {
        ApprovalRequest req = findActiveRequest(id);
        if (req.getStatus() != RequestStatus.SUBMITTED && req.getStatus() != RequestStatus.UNDER_REVIEW) {
            throw new InvalidWorkflowStateException("Request must be SUBMITTED or UNDER_REVIEW to be decided");
        }

        User actor = userService.findUserEntity(dto.getActorId());
        if (!actor.isActive()) {
            throw new UnauthorizedActionException("Inactive user cannot review requests");
        }
        if (actor.getRole() != Role.REVIEWER && actor.getRole() != Role.ADMIN) {
            throw new UnauthorizedActionException("Only REVIEWER or ADMIN users can approve or reject requests");
        }
        if (req.getRequesterId().equals(actor.getId())) {
            throw new UnauthorizedActionException("Requester cannot approve or reject their own request");
        }

        Instant now = Instant.now();
        RequestStatus previousStatus = req.getStatus();

        req.setReviewerId(actor.getId());
        req.setReviewerSnapshot(toSnapshot(actor));
        req.setStatus(targetStatus);
        req.setUpdatedAt(now);

        if (req.getSla() != null && req.getSla().getDueAt() != null) {
            req.getSla().setBreached(now.isAfter(req.getSla().getDueAt()));
        }

        req.setDecision(new Decision(
                targetStatus,
                actor.getId(),
                actor.getFullName(),
                dto.getDecisionComment(),
                now
        ));

        req.getHistory().add(new HistoryEntry(
                targetStatus.name(),
                previousStatus,
                targetStatus,
                actor.getId(),
                actor.getFullName(),
                dto.getDecisionComment(),
                now
        ));

        return ApprovalRequestResponseDto.fromEntity(requestRepository.save(req));
    }

    private ApprovalRequest findActiveRequest(String id) {
        return requestRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request not found with id: " + id));
    }

    private User validateReviewer(String reviewerId, String requesterId) {
        if (reviewerId.equals(requesterId)) {
            throw new UnauthorizedActionException("Requester cannot be assigned as reviewer");
        }
        User reviewer = userService.findUserEntity(reviewerId);
        if (!reviewer.isActive()) {
            throw new UnauthorizedActionException("Assigned reviewer is inactive");
        }
        if (reviewer.getRole() != Role.REVIEWER && reviewer.getRole() != Role.ADMIN) {
            throw new UnauthorizedActionException("Assigned user must have REVIEWER or ADMIN role");
        }
        return reviewer;
    }

    private UserSnapshot toSnapshot(User user) {
        return new UserSnapshot(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getDepartment(),
                user.getRole()
        );
    }

    private int resolveSlaHours(RequestPriority priority) {
        return switch (priority) {
            case CRITICAL -> 4;
            case HIGH -> 24;
            case MEDIUM -> 48;
            case LOW -> 72;
        };
    }

    private String generateRequestNumber() {
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "REQ-" + Year.now().getValue() + "-" + suffix;
    }
}
