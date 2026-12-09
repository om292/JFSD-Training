package com.user.management.UserRegistration.service;

import com.user.management.UserRegistration.config.PasswordConfig;
import com.user.management.UserRegistration.common.exception.DuplicateEmailException;
import com.user.management.UserRegistration.common.exception.ResourceNotFoundException;
import com.user.management.UserRegistration.dto.RegisterRequest;
import com.user.management.UserRegistration.dto.UpdateUserRequest;
import com.user.management.UserRegistration.dto.UserResponse;
import com.user.management.UserRegistration.model.User;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class UserService {
    private final ConcurrentHashMap<Long, User> users = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final PasswordConfig passwordConfig;

    public UserService(PasswordConfig passwordConfig) {
        this.passwordConfig = passwordConfig;
    }

    public UserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        ensureEmailAvailable(email, null);

        User user = new User(nextId.getAndIncrement(), request.getName().trim(), email,
                passwordConfig.encode(request.getPassword()), request.getPhoneNumber().trim(),
                LocalDateTime.now());
        users.put(user.getId(), user);
        return toResponse(user);
    }

    public List<UserResponse> getAllUsers() {
        return users.values().stream()
                .sorted(Comparator.comparing(User::getId))
                .map(this::toResponse)
                .toList();
    }

    public UserResponse getUserById(Long id) {
        return toResponse(findUser(id));
    }

    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        User user = findUser(id);
        String email = normalizeEmail(request.getEmail());
        ensureEmailAvailable(email, id);

        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPhoneNumber(request.getPhoneNumber().trim());
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPasswordHash(passwordConfig.encode(request.getPassword()));
        }
        return toResponse(user);
    }

    public void deleteUser(Long id) {
        if (users.remove(id) == null) {
            throw new ResourceNotFoundException("User not found with ID: " + id);
        }
    }

    private User findUser(Long id) {
        User user = users.get(id);
        if (user == null) {
            throw new ResourceNotFoundException("User not found with ID: " + id);
        }
        return user;
    }

    private void ensureEmailAvailable(String email, Long currentUserId) {
        boolean exists = users.values().stream().anyMatch(user ->
                user.getEmail().equalsIgnoreCase(email)
                        && !user.getId().equals(currentUserId));
        if (exists) {
            throw new DuplicateEmailException("An account with this email already exists");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(),
                user.getPhoneNumber(), user.getCreatedAt());
    }
}
