package com.elif0luna.supportticket.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.ResponseEntity;
import com.elif0luna.supportticket.response.ApiResponse;
import com.elif0luna.supportticket.dto.user.CreateUserRequest;
import com.elif0luna.supportticket.dto.user.UpdateUserRequest;
import com.elif0luna.supportticket.dto.user.UserResponse;
import com.elif0luna.supportticket.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {
    
    private final UserService userService;
    
    public UserController(UserService userService) {
        this.userService = userService;
    }
    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> createUser(@Valid @RequestBody CreateUserRequest request){
        UserResponse user = userService.createUser(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(201, "User created successfully", user));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers(){
        List<UserResponse> response = userService.getAllUsers();
        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "Users retrieved successfully",
                        response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long id){
        UserResponse response = userService.getUserById(id);
        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "User retrieved successfully",
                        response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(@RequestBody UpdateUserRequest request, @PathVariable Long id){
        UserResponse response = userService.updateUser(id, request);
        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "User updated successfully",
                        response));
    }
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(@RequestBody UpdateUserStatusRequest request, @PathVariable Long id){
        UserResponse response = userService.updateUserStatus(id, request);
        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "User updated successfully",
                        response));
    }
}
