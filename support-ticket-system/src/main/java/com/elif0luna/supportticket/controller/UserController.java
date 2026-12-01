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
import org.springframework.security.access.annotation.Secured;

import com.elif0luna.supportticket.response.ApiResponse;
import com.elif0luna.supportticket.dto.user.CreateUserRequest;
import com.elif0luna.supportticket.dto.user.UpdateUserRequest;
import com.elif0luna.supportticket.dto.user.UpdateUserStatusRequest;
import com.elif0luna.supportticket.dto.user.ReviewUserRoleRequest;
import com.elif0luna.supportticket.dto.user.UserResponse;
import com.elif0luna.supportticket.service.UserService;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import java.util.List;
import com.elif0luna.supportticket.util.ResponseUtils;

@RestController
@RequestMapping("/users")
public class UserController {
    
    private final UserService userService;
    
    public UserController(UserService userService) {
        this.userService = userService;
    }
    @Secured("ROLE_ADMIN")
    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> createUser(@Valid @RequestBody CreateUserRequest request){
        return ResponseUtils.getResponse(HttpStatus.CREATED, "User created successfully", userService.createUser(request));
    }
    @Secured({"ROLE_ADMIN", "ROLE_SUPPORT"})
    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers(){
        return ResponseUtils.getResponse(HttpStatus.OK, "Users retrieved successfully", userService.getAllUsers());
    }
    @Secured({"ROLE_ADMIN", "ROLE_SUPPORT"})
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long id){
        return ResponseUtils.getResponse(HttpStatus.OK, "Users fetched successfully",userService.getUserById(id));
    }
    @Secured("ROLE_ADMIN")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(@Valid @RequestBody UpdateUserRequest request, @PathVariable Long id){
        return ResponseUtils.getResponse(HttpStatus.OK, "User updated successfully", userService.updateUser(id,request));
    }
    @Secured("ROLE_ADMIN")
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(@Valid @RequestBody UpdateUserStatusRequest request, @PathVariable Long id){
        return ResponseUtils.getResponse(HttpStatus.OK, "User status updated successfully", userService.updateUserStatus(id,request));
    }
    @Secured("ROLE_ADMIN")
    @PatchMapping("/{id}/role-request")
    public ResponseEntity<ApiResponse<UserResponse>> reviewRoleRequest(
            @PathVariable Long id,
            @Valid @RequestBody ReviewUserRoleRequest request) {
        return ResponseUtils.getResponse(
                HttpStatus.OK,
                Boolean.TRUE.equals(request.getApproved()) ? "Support role request approved" : "Support role request declined",
                userService.reviewRoleRequest(id, request));
    }
}
