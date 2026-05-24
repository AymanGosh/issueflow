package com.att.tdp.issueflow.ticket;

import com.att.tdp.issueflow.security.UserPrincipal;
import com.att.tdp.issueflow.ticket.dto.CreateTicketRequest;
import com.att.tdp.issueflow.ticket.dto.TicketResponse;
import com.att.tdp.issueflow.ticket.dto.UpdateTicketRequest;
import com.att.tdp.issueflow.ticket.dto.UpdateTicketStatusRequest;
import com.att.tdp.issueflow.ticket.dto.WorkloadEntry;
import com.att.tdp.issueflow.user.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/projects/{projectId}")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @PostMapping("/tickets")
    public ResponseEntity<TicketResponse> createTicket(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateTicketRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ticketService.createTicket(projectId, request, currentUser(authentication)));
    }

    @GetMapping("/tickets")
    public List<TicketResponse> listTickets(@PathVariable Long projectId) {
        return ticketService.listTickets(projectId);
    }

    @GetMapping("/tickets/{ticketId}")
    public TicketResponse getTicket(
            @PathVariable Long projectId,
            @PathVariable Long ticketId) {
        return ticketService.getTicket(projectId, ticketId);
    }

    @PatchMapping("/tickets/{ticketId}")
    public TicketResponse updateTicket(
            @PathVariable Long projectId,
            @PathVariable Long ticketId,
            @Valid @RequestBody UpdateTicketRequest request,
            Authentication authentication) {
        return ticketService.updateTicket(projectId, ticketId, request, currentUser(authentication));
    }

    @PatchMapping("/tickets/{ticketId}/status")
    public TicketResponse updateStatus(
            @PathVariable Long projectId,
            @PathVariable Long ticketId,
            @Valid @RequestBody UpdateTicketStatusRequest request,
            Authentication authentication) {
        return ticketService.updateStatus(projectId, ticketId, request, currentUser(authentication));
    }

    @DeleteMapping("/tickets/{ticketId}")
    public ResponseEntity<Void> deleteTicket(
            @PathVariable Long projectId,
            @PathVariable Long ticketId,
            Authentication authentication) {
        ticketService.deleteTicket(projectId, ticketId, currentUser(authentication));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/tickets/deleted")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TicketResponse> listDeletedTickets(@PathVariable Long projectId) {
        return ticketService.listDeletedTickets(projectId);
    }

    @PostMapping("/tickets/{ticketId}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    public TicketResponse restoreTicket(
            @PathVariable Long projectId,
            @PathVariable Long ticketId,
            Authentication authentication) {
        return ticketService.restoreTicket(projectId, ticketId, currentUser(authentication));
    }

    @GetMapping("/workload")
    public List<WorkloadEntry> listWorkload(@PathVariable Long projectId) {
        return ticketService.listWorkload(projectId);
    }

    private User currentUser(Authentication authentication) {
        if (authentication == null) return null;
        if (authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getUser();
        }
        return null;
    }
}
