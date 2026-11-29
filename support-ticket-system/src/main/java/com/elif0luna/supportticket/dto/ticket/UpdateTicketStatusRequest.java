package com.elif0luna.supportticket.dto.ticket;

import jakarta.validation.constraints.NotNull;
import com.elif0luna.supportticket.enums.TicketStatus;
import com.elif0luna.supportticket.exception.InvalidTicketStatusException;

public class UpdateTicketStatusRequest {
    @NotNull(message = "Status is required")
    private TicketStatus status;

    public TicketStatus getStatus() {
        return status;
    }
    public void setStatus(TicketStatus status) {
        this.status = status;
    } 
    public void validateStatusTransition(TicketStatus current) {
        if (current == TicketStatus.CLOSED) {
            throw new InvalidTicketStatusException("Cannot change status of a closed ticket.");
        }
        if (current == TicketStatus.CANCELLED){
            throw new InvalidTicketStatusException("Cannot change status of a cancelled ticket.");
        }
        if (current == TicketStatus.OPEN && this.status != TicketStatus.ASSIGNED && this.status != TicketStatus.CANCELLED) {
            throw new InvalidTicketStatusException("Open ticket can only be assigned or cancelled.");
        }
        if (current == TicketStatus.ASSIGNED && this.status != TicketStatus.CANCELLED && this.status != TicketStatus.IN_PROGRESS) {
            throw new InvalidTicketStatusException("Assigned ticket can only be moved to In Progress or Cancelled.");
        }
        if (current == TicketStatus.IN_PROGRESS && this.status != TicketStatus.WAITING_FOR_USER && this.status != TicketStatus.RESOLVED) {
            throw new InvalidTicketStatusException("In Progress ticket can only be moved to Resolved or Waiting for User.");
        }
        if (current == TicketStatus.WAITING_FOR_USER && this.status != TicketStatus.IN_PROGRESS) {
            throw new InvalidTicketStatusException("Waiting for User ticket can only be moved to In Progress");
        }
        if (current == TicketStatus.RESOLVED && this.status != TicketStatus.CLOSED && this.status != TicketStatus.IN_PROGRESS) {
            throw new InvalidTicketStatusException("Resolved ticket can only be moved to Closed or In Progress.");
        }
    }
}