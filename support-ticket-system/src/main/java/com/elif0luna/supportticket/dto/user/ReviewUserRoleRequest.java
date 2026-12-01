package com.elif0luna.supportticket.dto.user;

import jakarta.validation.constraints.NotNull;

public class ReviewUserRoleRequest {
    @NotNull(message = "Approval decision is required.")
    private Boolean approved;

    public Boolean getApproved() { return approved; }
    public void setApproved(Boolean approved) { this.approved = approved; }
}
