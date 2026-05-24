package com.att.tdp.issueflow.ticket.dto;

import com.att.tdp.issueflow.ticket.TicketPriority;
import com.att.tdp.issueflow.ticket.TicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateTicketRequest {

    @Size(max = 255)
    private String title;

    private String description;

    private TicketStatus status;

    private TicketPriority priority;

    private Long assigneeId;

    @NotNull
    private Long version;
}
