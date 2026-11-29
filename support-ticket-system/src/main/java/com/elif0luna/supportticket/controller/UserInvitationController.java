package com.elif0luna.supportticket.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.elif0luna.supportticket.dto.auth.AcceptInvitationRequest;
import com.elif0luna.supportticket.dto.auth.InvitationDetails;
import com.elif0luna.supportticket.dto.auth.InvitationTokenRequest;
import com.elif0luna.supportticket.dto.user.CreateUserInvitationRequest;
import com.elif0luna.supportticket.response.ApiResponse;
import com.elif0luna.supportticket.service.UserInvitationService;
import com.elif0luna.supportticket.util.ResponseUtils;

import jakarta.validation.Valid;

@RestController
public class UserInvitationController {
    private final UserInvitationService invitationService;

    public UserInvitationController(UserInvitationService invitationService) {
        this.invitationService = invitationService;
    }

    @PostMapping("/users/invitations")
    @Secured("ROLE_ADMIN")
    public ResponseEntity<ApiResponse<Void>> createInvitation(
            @Valid @RequestBody CreateUserInvitationRequest request) {
        invitationService.createInvitation(request);
        return ResponseUtils.getResponse(HttpStatus.ACCEPTED, "Invitation email sent", null);
    }

    @PostMapping("/auth/invitations/inspect")
    public ResponseEntity<ApiResponse<InvitationDetails>> inspectInvitation(
            @Valid @RequestBody InvitationTokenRequest request) {
        return ResponseUtils.getResponse(
                HttpStatus.OK,
                "Invitation retrieved",
                invitationService.inspectInvitation(request.getToken()));
    }

    @PostMapping("/auth/invitations/accept")
    public ResponseEntity<ApiResponse<Void>> acceptInvitation(
            @Valid @RequestBody AcceptInvitationRequest request) {
        invitationService.acceptInvitation(request);
        return ResponseUtils.getResponse(
                HttpStatus.CREATED,
                "Account created. Check your email to verify the address before signing in.",
                null);
    }
}
