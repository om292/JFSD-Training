package com.example.workflow.controller;

import com.example.workflow.dto.request.CreateUserRequestDto;
import com.example.workflow.dto.response.ApiResponse;
import com.example.workflow.dto.response.UserResponseDto;
import com.example.workflow.enums.Role;
import com.example.workflow.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserResponseDto>> createUser(@Valid @RequestBody CreateUserRequestDto dto) {
        UserResponseDto created = userService.createUser(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("User created successfully", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponseDto>>> getAllUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean activeOnly) {
        return ResponseEntity.ok(ApiResponse.ok("Users retrieved", userService.getAllUsers(role, activeOnly)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponseDto>> getUserById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("User retrieved", userService.getUserById(id)));
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<ApiResponse<UserResponseDto>> updateActiveStatus(
            @PathVariable String id,
            @RequestBody Map<String, Boolean> body) {
        boolean active = Boolean.TRUE.equals(body.get("active"));
        return ResponseEntity.ok(ApiResponse.ok("User status updated", userService.updateUserActiveStatus(id, active)));
    }
}
