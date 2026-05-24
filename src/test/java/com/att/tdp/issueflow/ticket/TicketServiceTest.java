package com.att.tdp.issueflow.ticket;

import com.att.tdp.issueflow.dependency.TicketDependencyRepository;
import com.att.tdp.issueflow.exception.BusinessRuleException;
import com.att.tdp.issueflow.project.Project;
import com.att.tdp.issueflow.project.ProjectRepository;
import com.att.tdp.issueflow.ticket.dto.TicketResponse;
import com.att.tdp.issueflow.ticket.dto.UpdateTicketRequest;
import com.att.tdp.issueflow.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock private TicketRepository ticketRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private UserRepository userRepository;
    @Mock private TicketDependencyRepository ticketDependencyRepository;

    @InjectMocks private TicketService ticketService;

    private Ticket ticket;

    @BeforeEach
    void setUp() {
        Project project = new Project();
        project.setId(10L);

        ticket = new Ticket();
        ticket.setId(1L);
        ticket.setTitle("Fix bug");
        ticket.setPriority(TicketPriority.MEDIUM);
        ticket.setType(TicketType.BUG);
        ticket.setProject(project);
        ticket.setVersion(0L);
    }

    private UpdateTicketRequest requestWithStatus(TicketStatus status) {
        UpdateTicketRequest req = new UpdateTicketRequest();
        req.setVersion(0L);
        req.setStatus(status);
        return req;
    }

    // --- DONE ticket cannot be modified ---

    @Test
    void updateTicket_whenCurrentStatusIsDone_throwsBusinessRuleException() {
        ticket.setStatus(TicketStatus.DONE);
        when(ticketRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> ticketService.updateTicket(1L, requestWithStatus(TicketStatus.IN_REVIEW)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("DONE tickets cannot be modified");
    }

    @Test
    void updateTicket_whenCurrentStatusIsDone_rejectsNonStatusFieldsToo() {
        ticket.setStatus(TicketStatus.DONE);
        when(ticketRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(ticket));

        UpdateTicketRequest req = new UpdateTicketRequest();
        req.setVersion(0L);
        req.setTitle("New title");

        assertThatThrownBy(() -> ticketService.updateTicket(1L, req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("DONE tickets cannot be modified");
    }

    // --- Valid forward transitions ---

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
        "TODO,        IN_PROGRESS",
        "TODO,        IN_REVIEW",
        "TODO,        DONE",
        "IN_PROGRESS, IN_REVIEW",
        "IN_PROGRESS, DONE",
        "IN_REVIEW,   DONE"
    })
    void updateTicket_validForwardTransition_updatesStatus(TicketStatus from, TicketStatus to) {
        ticket.setStatus(from);
        when(ticketRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(ticket));

        if (to == TicketStatus.DONE) {
            when(ticketDependencyRepository.existsByTicketIdAndBlockedByStatusNot(1L, TicketStatus.DONE))
                    .thenReturn(false);
        }
        when(ticketRepository.save(any())).thenReturn(ticket);

        TicketResponse response = ticketService.updateTicket(1L, requestWithStatus(to));

        assertThat(response.getStatus()).isEqualTo(to);
    }

    // --- Invalid backward transitions ---

    @ParameterizedTest(name = "{0} -> {1} is forbidden")
    @CsvSource({
        "IN_PROGRESS, TODO",
        "IN_REVIEW,   TODO",
        "IN_REVIEW,   IN_PROGRESS",
        "TODO,        TODO",
        "IN_PROGRESS, IN_PROGRESS",
        "IN_REVIEW,   IN_REVIEW"
    })
    void updateTicket_backwardOrSameTransition_throwsBusinessRuleException(TicketStatus from, TicketStatus to) {
        ticket.setStatus(from);
        when(ticketRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> ticketService.updateTicket(1L, requestWithStatus(to)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Cannot transition from " + from + " to " + to);
    }

    // --- DONE transition blocked by unresolved dependencies ---

    @Test
    void updateTicket_transitionToDone_withUnresolvedBlockers_throwsBusinessRuleException() {
        ticket.setStatus(TicketStatus.IN_REVIEW);
        when(ticketRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(ticket));
        when(ticketDependencyRepository.existsByTicketIdAndBlockedByStatusNot(1L, TicketStatus.DONE))
                .thenReturn(true);

        assertThatThrownBy(() -> ticketService.updateTicket(1L, requestWithStatus(TicketStatus.DONE)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("unresolved blockers");
    }
}
