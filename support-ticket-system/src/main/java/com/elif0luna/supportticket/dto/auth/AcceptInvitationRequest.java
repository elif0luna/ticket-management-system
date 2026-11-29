package com.elif0luna.supportticket.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AcceptInvitationRequest {
    @NotBlank
    @Size(max = 128)
    private String token;

    @NotBlank(message = "Password is required.")
    @Size(min = 12, max = 128, message = "Password must be between 12 and 128 characters.")
    private String password;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
