package com.elif0luna.supportticket.dto.ticket;

import jakarta.validation.constraints.NotNull;

public class AssignTicketRequest {
    @NotNull(message = "Support user ID is required")
    private Long supportUserId;

    public Long getSupportUserId() {
        return supportUserId;
    }

    public void setSupportUserId(Long supportUserId) {
        this.supportUserId = supportUserId;
    }
}
