package com.elif0luna.supportticket.dto.user;

import com.elif0luna.supportticket.enums.UserRole;
import com.elif0luna.supportticket.enums.UserStatus;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateUserRequest {

    @NotBlank(message="First Name is required")
    @Size (max=100, message="First Name must be less than 100 characters")
    private String firstname;
    @NotBlank(message="Last Name is required")
    @Size (max=100, message="Last Name must be less than 100 characters")
    private String lastname;
    @NotBlank(message="Email is required")
    @Email (message="Invalid Email Format")
    private String email;

    @NotBlank(message="Password is required")
    @Size (min=12, max=128, message="Password must be between 12 and 128 characters")
    private String password;
    
    @NotNull(message="Role is required")
    private UserRole role;
    @NotBlank(message="Department is required")
    private String department;
    @NotNull(message="Status is required")
    private UserStatus status;
    public String getFirstName() {
        return firstname;
    }
    public void setFirstName(String firstname) {
        this.firstname = firstname;
    }
    public String getLastName() {
        return lastname;
    }
    public void setLastName(String lastname) {
        this.lastname = lastname;
    }
    public String getEmail() {
        return email;
    }
    public void setEmail(String email) {
        this.email = email;
    }
    public String getPassword() {
        return password;
    }
    public void setPassword(String password) {
        this.password = password;
    }
    public UserRole getRole() {
        return role;
    }
    public void setRole(UserRole role) {
        this.role = role;
    }
    public String getDepartment() {
        return department;
    }
    public void setDepartment(String department) {
        this.department = department;
    }
    public UserStatus getStatus() {
        return status;
    }
    public void setStatus(UserStatus status) {
        this.status = status;
    }
}
