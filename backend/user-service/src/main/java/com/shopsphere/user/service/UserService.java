package com.shopsphere.user.service;

import com.shopsphere.user.dto.*;
import com.shopsphere.user.entity.Role;

import java.util.List;

public interface UserService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    UserResponse getByEmail(String email);

    UserResponse getUserById(Long id, String requesterEmail, boolean isAdmin);

    UserResponse updateOwnProfile(String email, UpdateProfileRequest request);

    UserResponse updateUser(Long id, UpdateProfileRequest request, String requesterEmail, boolean isAdmin);

    UserResponse updateUserRole(Long id, Role role);

    List<UserResponse> getAllUsers();

    void deleteUser(Long id);
}
