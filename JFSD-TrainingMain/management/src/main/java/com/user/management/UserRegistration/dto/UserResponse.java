package com.user.management.UserRegistration.dto;

import java.time.LocalDateTime;

public record UserResponse(Long id, String name, String email,
                           String phoneNumber, LocalDateTime createdAt) {
}
