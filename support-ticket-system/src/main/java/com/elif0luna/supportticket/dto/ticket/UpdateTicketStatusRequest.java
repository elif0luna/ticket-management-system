package com.elif0luna.supportticket.dto.ticket;

import jakarta.validation.constraints.NotNull;
import com.elif0luna.supportticket.enums.TicketStatus;

public class UpdateTicketStatusRequest {
    @NotNull(message = "Status is required")
    private TicketStatus status;

    public TicketStatus getStatus() {
        return status;
    }
    public void setStatus(TicketStatus status) {
        this.status = status;
    } 
}