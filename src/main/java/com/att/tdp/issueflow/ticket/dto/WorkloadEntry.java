package com.att.tdp.issueflow.ticket.dto;

import lombok.Getter;

@Getter
public class WorkloadEntry {

    private final Long userId;
    private final String username;
    private final long openTicketCount;

    public WorkloadEntry(Long userId, String username, long openTicketCount) {
        this.userId = userId;
        this.username = username;
        this.openTicketCount = openTicketCount;
    }

    public static WorkloadEntry fromRow(Object[] row) {
        return new WorkloadEntry(
                ((Number) row[0]).longValue(),
                (String) row[1],
                ((Number) row[2]).longValue()
        );
    }
}
