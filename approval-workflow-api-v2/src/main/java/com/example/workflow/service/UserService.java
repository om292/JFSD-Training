package com.example.workflow.service;

import com.example.workflow.dto.request.CreateUserRequestDto;
import com.example.workflow.dto.response.UserResponseDto;
import com.example.workflow.enums.Role;
import com.example.workflow.exception.DuplicateResourceException;
import com.example.workflow.exception.ResourceNotFoundException;
import com.example.workflow.model.User;
import com.example.workflow.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponseDto createUser(CreateUserRequestDto dto) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new DuplicateResourceException("Username already exists: " + dto.getUsername());
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new DuplicateResourceException("Email already exists: " + dto.getEmail());
        }

        Instant now = Instant.now();
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setEmail(dto.getEmail());
        user.setFullName(dto.getFullName());
        user.setDepartment(dto.getDepartment());
        user.setRole(dto.getRole());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setActive(true);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        return UserResponseDto.fromEntity(userRepository.save(user));
    }

    public List<UserResponseDto> getAllUsers(Role role, Boolean activeOnly) {
        List<User> users;
        if (role != null) {
            users = userRepository.findByRole(role);
        } else if (Boolean.TRUE.equals(activeOnly)) {
            users = userRepository.findByActiveTrue();
        } else {
            users = userRepository.findAll();
        }
        return users.stream().map(UserResponseDto::fromEntity).toList();
    }

    public UserResponseDto getUserById(String id) {
        return UserResponseDto.fromEntity(findUserEntity(id));
    }

    public UserResponseDto updateUserActiveStatus(String id, boolean active) {
        User user = findUserEntity(id);
        user.setActive(active);
        user.setUpdatedAt(Instant.now());
        return UserResponseDto.fromEntity(userRepository.save(user));
    }

    public User findUserEntity(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }
}
