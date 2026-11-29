package com.elif0luna.supportticket.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;

import com.elif0luna.supportticket.dto.ticket.CreateTicketRequest;
import com.elif0luna.supportticket.response.ApiResponse;
import com.elif0luna.supportticket.dto.ticket.TicketResponse;
import com.elif0luna.supportticket.service.TicketService;
import com.elif0luna.supportticket.util.ResponseUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import com.elif0luna.supportticket.dto.ticket.UpdateTicketStatusRequest;
import com.elif0luna.supportticket.dto.ticket.AssignTicketRequest;


@RestController 
@RequestMapping ("/tickets")
public class TicketController {

    private final TicketService ticketService;
    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }
    @Secured({"ROLE_ADMIN", "ROLE_EMPLOYEE"})
    @PostMapping
    public ResponseEntity<ApiResponse<TicketResponse>> createTicket(@Valid @RequestBody CreateTicketRequest request) {
        TicketResponse response = ticketService.createTicket(request);
        return ResponseUtils.getResponse(HttpStatus.CREATED, "Ticket created successfully", response);
    }
    @Secured({"ROLE_ADMIN", "ROLE_EMPLOYEE", "ROLE_SUPPORT"})
    @GetMapping
    public ResponseEntity<ApiResponse<List<TicketResponse>>> getAllTickets() {
        List<TicketResponse> response = ticketService.getAllTickets();
        return ResponseUtils.getResponse(HttpStatus.OK, "Tickets retrieved successfully", response);
    }
    @Secured({"ROLE_ADMIN", "ROLE_EMPLOYEE", "ROLE_SUPPORT"})
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TicketResponse>> getTicketById(@PathVariable Long id) {
        TicketResponse response = ticketService.getTicketById(id);
        return ResponseUtils.getResponse(HttpStatus.OK, "Ticket retrieved successfully", response);
    }
    @Secured({"ROLE_ADMIN", "ROLE_EMPLOYEE", "ROLE_SUPPORT"})
    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<TicketResponse>>> getMyTickets() {
        List<TicketResponse> response = ticketService.getMyTickets();
        return ResponseUtils.getResponse(HttpStatus.OK, "Tickets retrieved successfully", response);
    }
    @Secured({"ROLE_ADMIN", "ROLE_SUPPORT"})
    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<TicketResponse>> updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateTicketStatusRequest request) {
        TicketResponse response = ticketService.updateStatus(id, request);
        return ResponseUtils.getResponse(HttpStatus.OK, "Ticket status updated successfully", response);
    }
    @Secured({"ROLE_ADMIN", "ROLE_SUPPORT"})
    @PutMapping("/{id}/assign")
    public ResponseEntity<ApiResponse<TicketResponse>> assignTicket(@PathVariable Long id, @Valid @RequestBody AssignTicketRequest request) {
        TicketResponse response = ticketService.assignTicket(id, request);
        return ResponseUtils.getResponse(HttpStatus.OK, "Ticket assigned successfully", response);
    }
    @Secured("ROLE_ADMIN")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> cancelTicket(@PathVariable Long id) {
        ticketService.cancelTicket(id);
        return ResponseUtils.getResponse(HttpStatus.OK, "Ticket cancelled successfully", null);
    }
    
}
