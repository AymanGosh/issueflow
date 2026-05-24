package com.att.tdp.issueflow.ticket;

public enum TicketPriority {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL;

    public boolean isBelowCritical() {
        return this.ordinal() < CRITICAL.ordinal();
    }

    public TicketPriority escalate() {
        return values()[this.ordinal() + 1];
    }
}
