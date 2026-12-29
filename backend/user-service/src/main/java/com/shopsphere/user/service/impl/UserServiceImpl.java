package com.shopsphere.user.service.impl;

import com.shopsphere.user.dto.*;
import com.shopsphere.user.entity.Role;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.exception.DuplicateEmailException;
import com.shopsphere.user.exception.InvalidCredentialsException;
import com.shopsphere.user.exception.ResourceNotFoundException;
import com.shopsphere.user.repository.UserRepository;
import com.shopsphere.user.security.JwtService;
import com.shopsphere.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateEmailException("An account with email '" + normalizedEmail + "' already exists.");
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword())); // Always BCrypt hash
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        user.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
        user.setRole(Role.CUSTOMER); // Self-registration never grants ADMIN

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);
        log.info("Registered new customer userId={} email={}", saved.getId(), saved.getEmail());

        return new AuthResponse(token, jwtService.getExpirationMs(), mapToResponse(saved));
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password."));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid email or password.");
        }

        String token = jwtService.generateToken(user);
        log.info("User logged in userId={} role={}", user.getId(), user.getRole());

        return new AuthResponse(token, jwtService.getExpirationMs(), mapToResponse(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getByEmail(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return mapToResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id, String requesterEmail, boolean isAdmin) {
        User user = findByIdOrThrow(id);
        if (!isAdmin && !user.getEmail().equalsIgnoreCase(requesterEmail)) {
            throw new AccessDeniedException("You can only view your own profile.");
        }
        return mapToResponse(user);
    }

    @Override
    @Transactional
    public UserResponse updateOwnProfile(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        applyProfileUpdate(user, request);
        User saved = userRepository.save(user);
        log.info("Updated own profile for userId={}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long id, UpdateProfileRequest request, String requesterEmail, boolean isAdmin) {
        User user = findByIdOrThrow(id);
        if (!isAdmin && !user.getEmail().equalsIgnoreCase(requesterEmail)) {
            throw new AccessDeniedException("You can only update your own profile.");
        }
        applyProfileUpdate(user, request);
        return mapToResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse updateUserRole(Long id, Role role) {
        User user = findByIdOrThrow(id);
        user.setRole(role);
        User saved = userRepository.save(user);
        log.info("Updated role for userId={} to {}", id, role);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        User user = findByIdOrThrow(id);
        userRepository.delete(user);
        log.info("Deleted user id={}", id);
    }

    private User findByIdOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private void applyProfileUpdate(User user, UpdateProfileRequest request) {
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        user.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
    }

    private UserResponse mapToResponse(User user) {
        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setFullName(user.getFullName());
        response.setEmail(user.getEmail());
        response.setPhone(user.getPhone());
        response.setAddress(user.getAddress());
        response.setRole(user.getRole());
        response.setCreatedAt(user.getCreatedAt());
        response.setUpdatedAt(user.getUpdatedAt());
        return response;
    }
}
