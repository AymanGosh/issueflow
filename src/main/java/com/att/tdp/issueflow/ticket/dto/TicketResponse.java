package com.att.tdp.issueflow.ticket.dto;

import com.att.tdp.issueflow.ticket.Ticket;
import com.att.tdp.issueflow.ticket.TicketPriority;
import com.att.tdp.issueflow.ticket.TicketStatus;
import com.att.tdp.issueflow.ticket.TicketType;
import com.att.tdp.issueflow.user.dto.UserSummary;
import lombok.Getter;

import java.time.Instant;

@Getter
public class TicketResponse {

    private final Long id;
    private final String title;
    private final String description;
    private final TicketStatus status;
    private final TicketPriority priority;
    private final TicketType type;
    private final Long projectId;
    private final UserSummary assignee;
    private final Instant dueDate;
    private final boolean overdue;
    private final boolean deleted;
    private final Long version;
    private final Instant createdAt;
    private final Instant updatedAt;

    private TicketResponse(Ticket ticket) {
        this.id = ticket.getId();
        this.title = ticket.getTitle();
        this.description = ticket.getDescription();
        this.status = ticket.getStatus();
        this.priority = ticket.getPriority();
        this.type = ticket.getType();
        this.projectId = ticket.getProject().getId();
        this.assignee = UserSummary.from(ticket.getAssignee());
        this.dueDate = ticket.getDueDate();
        this.overdue = ticket.isOverdue();
        this.deleted = ticket.isDeleted();
        this.version = ticket.getVersion();
        this.createdAt = ticket.getCreatedAt();
        this.updatedAt = ticket.getUpdatedAt();
    }

    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(ticket);
    }
}
