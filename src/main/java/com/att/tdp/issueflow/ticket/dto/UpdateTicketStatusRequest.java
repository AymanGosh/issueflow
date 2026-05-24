package com.att.tdp.issueflow.ticket.dto;

import com.att.tdp.issueflow.ticket.TicketStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateTicketStatusRequest {

    @NotNull
    private TicketStatus status;

    @NotNull
    private Long version;
}
