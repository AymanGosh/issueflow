package com.att.tdp.issueflow.ticket.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class ImportSummaryResponse {

    private final int created;
    private final int failed;
    private final List<String> errors;

    public ImportSummaryResponse(int created, int failed, List<String> errors) {
        this.created = created;
        this.failed = failed;
        this.errors = errors;
    }
}
