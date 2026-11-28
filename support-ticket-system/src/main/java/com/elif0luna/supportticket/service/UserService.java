package com.elif0luna.supportticket.service;

import com.elif0luna.supportticket.dto.user.CreateUserRequest;
import com.elif0luna.supportticket.dto.user.UserResponse;
import com.elif0luna.supportticket.dto.user.UpdateUserRequest;
import com.elif0luna.supportticket.dto.user.UpdateUserStatusRequest;

import java.util.List;

public interface UserService {
    public UserResponse createUser(CreateUserRequest request);
    public List<UserResponse> getAllUsers();
    public UserResponse getUserById(Long id);
    public UserResponse updateUser(Long id, UpdateUserRequest request);
    public UserResponse updateUserStatus(Long id, UpdateUserStatusRequest request);
}
