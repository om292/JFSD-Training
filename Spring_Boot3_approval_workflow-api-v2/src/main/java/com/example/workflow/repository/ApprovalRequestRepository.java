package com.example.workflow.repository;

import com.example.workflow.enums.RequestStatus;
import com.example.workflow.model.ApprovalRequest;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ApprovalRequestRepository extends MongoRepository<ApprovalRequest, String> {
    Optional<ApprovalRequest> findByIdAndDeletedFalse(String id);
    Optional<ApprovalRequest> findByRequestNumberAndDeletedFalse(String requestNumber);
    List<ApprovalRequest> findByDeletedFalse();
    List<ApprovalRequest> findByStatusAndDeletedFalse(RequestStatus status);
    List<ApprovalRequest> findByRequesterIdAndDeletedFalse(String requesterId);
    List<ApprovalRequest> findByReviewerIdAndDeletedFalse(String reviewerId);
}
