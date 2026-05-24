package com.att.tdp.issueflow.ticket;

import com.att.tdp.issueflow.dependency.TicketDependencyRepository;
import com.att.tdp.issueflow.exception.BusinessRuleException;
import com.att.tdp.issueflow.exception.ConflictException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.project.Project;
import com.att.tdp.issueflow.project.ProjectRepository;
import com.att.tdp.issueflow.ticket.dto.CreateTicketRequest;
import com.att.tdp.issueflow.ticket.dto.TicketResponse;
import com.att.tdp.issueflow.ticket.dto.UpdateTicketRequest;
import com.att.tdp.issueflow.user.User;
import com.att.tdp.issueflow.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TicketDependencyRepository ticketDependencyRepository;

    public TicketResponse createTicket(CreateTicketRequest request) {
        Project project = projectRepository.findByIdAndDeletedFalse(request.getProjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Project", request.getProjectId()));

        User assignee = null;
        if (request.getAssigneeId() != null) {
            assignee = userRepository.findById(request.getAssigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", request.getAssigneeId()));
        }

        Ticket ticket = new Ticket();
        ticket.setTitle(request.getTitle());
        ticket.setDescription(request.getDescription());
        ticket.setStatus(request.getStatus());
        ticket.setPriority(request.getPriority());
        ticket.setType(request.getType());
        ticket.setProject(project);
        ticket.setAssignee(assignee);

        return TicketResponse.from(ticketRepository.save(ticket));
    }

    @Transactional(readOnly = true)
    public TicketResponse getTicketById(Long id) {
        return TicketResponse.from(findActiveOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getTicketsByProject(Long projectId) {
        projectRepository.findByIdAndDeletedFalse(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));

        return ticketRepository.findAllByProjectIdAndDeletedFalse(projectId)
                .stream()
                .map(TicketResponse::from)
                .toList();
    }

    public TicketResponse updateTicket(Long id, UpdateTicketRequest request) {
        Ticket ticket = findActiveOrThrow(id);

        if (ticket.getStatus() == TicketStatus.DONE) {
            throw new BusinessRuleException("DONE tickets cannot be modified");
        }

        if (!ticket.getVersion().equals(request.getVersion())) {
            throw new ConflictException("Ticket was modified concurrently. Reload and try again.");
        }

        if (request.getTitle() != null)       ticket.setTitle(request.getTitle());
        if (request.getDescription() != null) ticket.setDescription(request.getDescription());
        if (request.getPriority() != null)    ticket.setPriority(request.getPriority());

        if (request.getStatus() != null) {
            if (!ticket.getStatus().canTransitionTo(request.getStatus())) {
                throw new BusinessRuleException(
                        "Cannot transition from " + ticket.getStatus() + " to " + request.getStatus());
            }
            if (request.getStatus() == TicketStatus.DONE &&
                    ticketDependencyRepository.existsByTicketIdAndBlockedByStatusNot(id, TicketStatus.DONE)) {
                throw new BusinessRuleException("Ticket has unresolved blockers and cannot transition to DONE");
            }
            ticket.setStatus(request.getStatus());
        }

        if (request.getAssigneeId() != null) {
            User assignee = userRepository.findById(Objects.requireNonNull(request.getAssigneeId()))
                    .orElseThrow(() -> new ResourceNotFoundException("User", request.getAssigneeId()));
            ticket.setAssignee(assignee);
        }

        return TicketResponse.from(ticketRepository.save(ticket));
    }

    public void deleteTicket(Long id) {
        Ticket ticket = findActiveOrThrow(id);
        ticket.setDeleted(true);
        ticketRepository.save(ticket);
    }

    private Ticket findActiveOrThrow(Long id) {
        return ticketRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
    }
}
