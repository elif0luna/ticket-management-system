package com.elif0luna.supportticket.service;

import com.elif0luna.supportticket.dto.user.CreateUserRequest;
import com.elif0luna.supportticket.dto.user.UserResponse;

import jakarta.validation.Valid;

import java.util.List;

public interface UserService {
    public UserResponse createUser(CreateUserRequest request);
    public List<UserResponse> getAllUsers();
    public UserResponse getUserById(Long id);
    public UserResponse updateUser(Long id, @Valid UpdateUserRequest request);
    public UserResponse updateUserStatus(Long id, UpdateUserStatusRequest request);
}
