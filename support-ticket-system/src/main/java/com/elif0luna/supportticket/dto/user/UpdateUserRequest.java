package com.elif0luna.supportticket.dto.user;

import com.elif0luna.supportticket.enums.UserRole;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UpdateUserRequest {
    @NotBlank(message="First Name is required")
    @Size (max=100, message="First Name must be less than 100 characters")
    private String firstname;
    
    @NotBlank(message="Last Name is required")
    @Size (max=100, message="Last Name must be less than 100 characters")
    private String lastname;

    @NotBlank(message="Email is required")
    @Email (message="Invalid Email Format")
    private String email;

    @NotBlank(message="Role is required")
    private UserRole role;
    @NotBlank(message="Department is required")
    private String department;
}
