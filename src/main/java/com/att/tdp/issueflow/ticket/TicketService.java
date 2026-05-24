package com.att.tdp.issueflow.ticket;

import com.att.tdp.issueflow.audit.AuditLogService;
import com.att.tdp.issueflow.dependency.TicketDependencyRepository;
import com.att.tdp.issueflow.exception.BusinessRuleException;
import com.att.tdp.issueflow.exception.ConflictException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.project.Project;
import com.att.tdp.issueflow.project.ProjectRepository;
import com.att.tdp.issueflow.ticket.dto.CreateTicketRequest;
import com.att.tdp.issueflow.ticket.dto.TicketResponse;
import com.att.tdp.issueflow.ticket.dto.UpdateTicketRequest;
import com.att.tdp.issueflow.ticket.dto.UpdateTicketStatusRequest;
import com.att.tdp.issueflow.ticket.dto.WorkloadEntry;
import com.att.tdp.issueflow.user.User;
import com.att.tdp.issueflow.user.UserRepository;
import com.att.tdp.issueflow.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TicketDependencyRepository ticketDependencyRepository;
    private final AuditLogService auditLogService;

    public TicketResponse createTicket(Long projectId, CreateTicketRequest request, User currentUser) {
        Project project = projectRepository.findByIdAndDeletedFalse(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));

        User assignee = resolveAssignee(request.getAssigneeId(), projectId);
        boolean autoAssigned = request.getAssigneeId() == null && assignee != null;

        Ticket ticket = new Ticket();
        ticket.setTitle(request.getTitle());
        ticket.setDescription(request.getDescription());
        ticket.setStatus(TicketStatus.TODO);
        ticket.setPriority(request.getPriority());
        ticket.setType(request.getType());
        ticket.setProject(project);
        ticket.setAssignee(assignee);
        ticket.setDueDate(request.getDueDate());

        Ticket saved = ticketRepository.save(ticket);

        auditLogService.log("CREATE", "TICKET", saved.getId(), currentUser, "USER");
        if (autoAssigned) {
            auditLogService.log("AUTO_ASSIGN", "TICKET", saved.getId(), null, "SYSTEM");
        }

        return TicketResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> listTickets(Long projectId) {
        requireProjectExists(projectId);
        return ticketRepository.findAllByProjectIdAndDeletedFalse(projectId)
                .stream()
                .map(TicketResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse getTicket(Long projectId, Long ticketId) {
        return TicketResponse.from(findActiveTicketInProject(projectId, ticketId));
    }

    public TicketResponse updateTicket(Long projectId, Long ticketId, UpdateTicketRequest request, User currentUser) {
        Ticket ticket = findActiveTicketInProject(projectId, ticketId);

        if (ticket.getStatus() == TicketStatus.DONE) {
            throw new BusinessRuleException("DONE tickets cannot be modified");
        }

        checkVersion(ticket, request.getVersion());

        if (request.getTitle() != null)      ticket.setTitle(request.getTitle());
        if (request.getDescription() != null) ticket.setDescription(request.getDescription());
        if (request.getDueDate() != null)     ticket.setDueDate(request.getDueDate());
        if (request.getType() != null)        ticket.setType(request.getType());

        if (request.getPriority() != null) {
            ticket.setPriority(request.getPriority());
            ticket.setOverdue(false); // manual priority change resets escalation state
        }

        if (request.getAssigneeId() != null) {
            User assignee = userRepository.findById(request.getAssigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", request.getAssigneeId()));
            if (assignee.getRole() != UserRole.DEVELOPER) {
                throw new BusinessRuleException("Assignee must have DEVELOPER role");
            }
            ticket.setAssignee(assignee);
        }

        Ticket saved = ticketRepository.save(ticket);
        auditLogService.log("UPDATE", "TICKET", saved.getId(), currentUser, "USER");
        return TicketResponse.from(saved);
    }

    public TicketResponse updateStatus(Long projectId, Long ticketId, UpdateTicketStatusRequest request, User currentUser) {
        Ticket ticket = findActiveTicketInProject(projectId, ticketId);

        checkVersion(ticket, request.getVersion());

        if (!ticket.getStatus().canTransitionTo(request.getStatus())) {
            throw new BusinessRuleException(
                    "Cannot transition from " + ticket.getStatus() + " to " + request.getStatus());
        }

        if (request.getStatus() == TicketStatus.DONE &&
                ticketDependencyRepository.existsByTicketIdAndBlockedByStatusNot(ticketId, TicketStatus.DONE)) {
            throw new BusinessRuleException("Ticket has unresolved blockers and cannot transition to DONE");
        }

        ticket.setStatus(request.getStatus());

        Ticket saved = ticketRepository.save(ticket);
        auditLogService.log("STATUS_CHANGE", "TICKET", saved.getId(), currentUser, "USER");
        return TicketResponse.from(saved);
    }

    public void deleteTicket(Long projectId, Long ticketId, User currentUser) {
        Ticket ticket = findActiveTicketInProject(projectId, ticketId);
        ticket.setDeleted(true);
        ticketRepository.save(ticket);
        auditLogService.log("DELETE", "TICKET", ticketId, currentUser, "USER");
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> listDeletedTickets(Long projectId) {
        requireProjectExists(projectId);
        return ticketRepository.findAllByProjectIdAndDeletedTrue(projectId)
                .stream()
                .map(TicketResponse::from)
                .toList();
    }

    public TicketResponse restoreTicket(Long projectId, Long ticketId, User currentUser) {
        requireProjectExists(projectId);
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        if (!ticket.getProject().getId().equals(projectId)) {
            throw new ResourceNotFoundException("Ticket", ticketId);
        }
        ticket.setDeleted(false);
        Ticket saved = ticketRepository.save(ticket);
        auditLogService.log("RESTORE", "TICKET", saved.getId(), currentUser, "USER");
        return TicketResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<WorkloadEntry> listWorkload(Long projectId) {
        requireProjectExists(projectId);
        return ticketRepository.findWorkloadByProject(projectId)
                .stream()
                .map(WorkloadEntry::fromRow)
                .toList();
    }

    // --- private helpers ---

    private Ticket findActiveTicketInProject(Long projectId, Long ticketId) {
        Ticket ticket = ticketRepository.findByIdAndDeletedFalse(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        if (!ticket.getProject().getId().equals(projectId)) {
            throw new ResourceNotFoundException("Ticket", ticketId);
        }
        return ticket;
    }

    private void requireProjectExists(Long projectId) {
        projectRepository.findByIdAndDeletedFalse(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));
    }

    private void checkVersion(Ticket ticket, Long clientVersion) {
        if (!ticket.getVersion().equals(clientVersion)) {
            throw new ConflictException("Ticket was modified concurrently. Reload and try again.");
        }
    }

    private User resolveAssignee(Long assigneeId, Long projectId) {
        if (assigneeId != null) {
            User assignee = userRepository.findById(assigneeId)
                    .orElseThrow(() -> new ResourceNotFoundException("User", assigneeId));
            if (assignee.getRole() != UserRole.DEVELOPER) {
                throw new BusinessRuleException("Assignee must have DEVELOPER role");
            }
            return assignee;
        }
        List<Object[]> rows = ticketRepository.findWorkloadByProject(projectId);
        if (rows.isEmpty()) return null;
        Long userId = ((Number) rows.get(0)[0]).longValue();
        return userRepository.findById(userId).orElse(null);
    }
}
