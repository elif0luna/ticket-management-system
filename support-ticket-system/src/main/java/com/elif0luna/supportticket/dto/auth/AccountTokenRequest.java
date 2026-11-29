package com.elif0luna.supportticket.dto.auth;

import jakarta.validation.constraints.NotBlank;

public class AccountTokenRequest {
    @NotBlank
    private String token;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
}
