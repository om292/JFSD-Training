package com.example.workflow.controller;

import com.example.workflow.dto.request.CreateApprovalRequestDto;
import com.example.workflow.dto.request.ReviewDecisionRequestDto;
import com.example.workflow.dto.request.SubmitApprovalRequestDto;
import com.example.workflow.dto.request.UpdateApprovalRequestDto;
import com.example.workflow.dto.response.ApiResponse;
import com.example.workflow.dto.response.ApprovalRequestResponseDto;
import com.example.workflow.enums.RequestStatus;
import com.example.workflow.service.ApprovalRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
public class ApprovalRequestController {

    private final ApprovalRequestService requestService;

    public ApprovalRequestController(ApprovalRequestService requestService) {
        this.requestService = requestService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ApprovalRequestResponseDto>> createRequest(
            @Valid @RequestBody CreateApprovalRequestDto dto) {
        ApprovalRequestResponseDto created = requestService.createDraft(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Draft request created", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ApprovalRequestResponseDto>>> getAllRequests(
            @RequestParam(required = false) RequestStatus status) {
        return ResponseEntity.ok(ApiResponse.ok("Requests retrieved", requestService.getAllRequests(status)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ApprovalRequestResponseDto>> getRequestById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Request retrieved", requestService.getRequestById(id)));
    }

    @GetMapping("/by-user/{userId}")
    public ResponseEntity<ApiResponse<List<ApprovalRequestResponseDto>>> getRequestsByUser(@PathVariable String userId) {
        return ResponseEntity.ok(ApiResponse.ok("User requests retrieved", requestService.getRequestsByUser(userId)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ApprovalRequestResponseDto>> updateDraft(
            @PathVariable String id,
            @Valid @RequestBody UpdateApprovalRequestDto dto) {
        return ResponseEntity.ok(ApiResponse.ok("Draft updated", requestService.updateDraft(id, dto)));
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<ApiResponse<ApprovalRequestResponseDto>> submitRequest(
            @PathVariable String id,
            @Valid @RequestBody SubmitApprovalRequestDto dto) {
        return ResponseEntity.ok(ApiResponse.ok("Request submitted", requestService.submitRequest(id, dto)));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<ApprovalRequestResponseDto>> approveRequest(
            @PathVariable String id,
            @Valid @RequestBody ReviewDecisionRequestDto dto) {
        return ResponseEntity.ok(ApiResponse.ok("Request approved", requestService.approveRequest(id, dto)));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<ApprovalRequestResponseDto>> rejectRequest(
            @PathVariable String id,
            @Valid @RequestBody ReviewDecisionRequestDto dto) {
        return ResponseEntity.ok(ApiResponse.ok("Request rejected", requestService.rejectRequest(id, dto)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteRequest(
            @PathVariable String id,
            @RequestParam String actorId) {
        requestService.softDeleteRequest(id, actorId);
        return ResponseEntity.ok(ApiResponse.ok("Request soft deleted", null));
    }
}
