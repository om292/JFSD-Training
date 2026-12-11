package com.user.management.UserRegistration.service;

import com.user.management.UserRegistration.config.PasswordConfig;
import com.user.management.UserRegistration.common.exception.DuplicateEmailException;
import com.user.management.UserRegistration.common.exception.ResourceNotFoundException;
import com.user.management.UserRegistration.dto.RegisterRequest;
import com.user.management.UserRegistration.dto.UpdateUserRequest;
import com.user.management.UserRegistration.dto.UserResponse;
import com.user.management.UserRegistration.model.User;
import com.user.management.UserRegistration.repository.UserRepository;
import com.user.management.UserRegistration.repository.SequenceGenerator;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordConfig passwordConfig;
    private final SequenceGenerator sequenceGenerator;

    public UserService(UserRepository userRepository, PasswordConfig passwordConfig,
                       SequenceGenerator sequenceGenerator) {
        this.userRepository = userRepository;
        this.passwordConfig = passwordConfig;
        this.sequenceGenerator = sequenceGenerator;
    }

    public UserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        ensureEmailAvailable(email, null);
        User user = new User(sequenceGenerator.nextValue("users"), request.getName().trim(), email,
                passwordConfig.encode(request.getPassword()), request.getPhoneNumber().trim(),
                LocalDateTime.now());
        return toResponse(userRepository.save(user));
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getId))
                .map(this::toResponse).toList();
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
        return toResponse(userRepository.save(user));
    }

    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User not found with ID: " + id);
        }
        userRepository.deleteById(id);
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
    }

    private void ensureEmailAvailable(String email, Long currentUserId) {
        userRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (currentUserId == null || !existing.getId().equals(currentUserId)) {
                throw new DuplicateEmailException("An account with this email already exists");
            }
        });
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(),
                user.getPhoneNumber(), user.getCreatedAt());
    }
}
