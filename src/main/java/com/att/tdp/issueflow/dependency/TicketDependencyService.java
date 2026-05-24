package com.att.tdp.issueflow.dependency;

import com.att.tdp.issueflow.dependency.dto.AddDependencyRequest;
import com.att.tdp.issueflow.dependency.dto.DependencyResponse;
import com.att.tdp.issueflow.exception.BusinessRuleException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.ticket.Ticket;
import com.att.tdp.issueflow.ticket.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class TicketDependencyService {

    private final TicketDependencyRepository dependencyRepository;
    private final TicketRepository ticketRepository;

    public DependencyResponse addDependency(Long ticketId, AddDependencyRequest request) {
        Long blockerId = request.getBlockerId();

        if (ticketId.equals(blockerId)) {
            throw new BusinessRuleException("A ticket cannot depend on itself");
        }

        Ticket ticket = findActiveTicketOrThrow(ticketId);
        Ticket blocker = findActiveTicketOrThrow(blockerId);

        if (!ticket.getProject().getId().equals(blocker.getProject().getId())) {
            throw new BusinessRuleException("Both tickets must belong to the same project");
        }

        if (dependencyRepository.existsByTicketIdAndBlockedById(ticketId, blockerId)) {
            throw new BusinessRuleException("Dependency already exists");
        }

        TicketDependency dep = new TicketDependency();
        dep.setTicket(ticket);
        dep.setBlockedBy(blocker);

        return DependencyResponse.from(dependencyRepository.save(dep));
    }

    @Transactional(readOnly = true)
    public List<DependencyResponse> getDependencies(Long ticketId) {
        findActiveTicketOrThrow(ticketId);

        return dependencyRepository.findAllByTicketId(ticketId)
                .stream()
                .map(DependencyResponse::from)
                .toList();
    }

    public void removeDependency(Long ticketId, Long blockerId) {
        findActiveTicketOrThrow(ticketId);

        if (!dependencyRepository.existsByTicketIdAndBlockedById(ticketId, blockerId)) {
            throw new ResourceNotFoundException("Dependency between tickets " + ticketId + " and " + blockerId + " not found");
        }

        dependencyRepository.deleteByTicketIdAndBlockedById(ticketId, blockerId);
    }

    private Ticket findActiveTicketOrThrow(Long id) {
        return ticketRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
    }
}
