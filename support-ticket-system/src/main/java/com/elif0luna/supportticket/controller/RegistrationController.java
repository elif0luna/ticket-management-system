package com.elif0luna.supportticket.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.elif0luna.supportticket.dto.auth.RegisterRequest;
import com.elif0luna.supportticket.response.ApiResponse;
import com.elif0luna.supportticket.service.UserService;
import com.elif0luna.supportticket.util.ResponseUtils;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class RegistrationController {
    private final UserService userService;

    public RegistrationController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Void>> register(@Valid @RequestBody RegisterRequest request) {
        userService.register(request);
        return ResponseUtils.getResponse(
                HttpStatus.CREATED,
                "Registration successful. You can now sign in.",
                null);
    }
}
