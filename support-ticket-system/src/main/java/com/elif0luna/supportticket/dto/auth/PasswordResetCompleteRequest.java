package com.elif0luna.supportticket.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class PasswordResetCompleteRequest {
    @NotBlank
    private String token;

    @NotBlank
    @Size(min = 12, max = 128, message = "Password must be between 12 and 128 characters.")
    private String newPassword;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
}
