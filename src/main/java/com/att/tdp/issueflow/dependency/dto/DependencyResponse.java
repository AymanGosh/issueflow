package com.att.tdp.issueflow.dependency.dto;

import com.att.tdp.issueflow.dependency.TicketDependency;
import com.att.tdp.issueflow.ticket.TicketStatus;
import lombok.Getter;

@Getter
public class DependencyResponse {

    private final Long ticketId;
    private final Long blockerId;
    private final String blockerTitle;
    private final TicketStatus blockerStatus;

    private DependencyResponse(TicketDependency dep) {
        this.ticketId = dep.getTicket().getId();
        this.blockerId = dep.getBlockedBy().getId();
        this.blockerTitle = dep.getBlockedBy().getTitle();
        this.blockerStatus = dep.getBlockedBy().getStatus();
    }

    public static DependencyResponse from(TicketDependency dep) {
        return new DependencyResponse(dep);
    }
}
