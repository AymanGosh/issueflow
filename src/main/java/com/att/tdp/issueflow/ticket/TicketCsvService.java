package com.att.tdp.issueflow.ticket;

import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.project.ProjectRepository;
import com.att.tdp.issueflow.ticket.dto.CreateTicketRequest;
import com.att.tdp.issueflow.ticket.dto.ImportSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketCsvService {

    private static final String[] HEADERS = {"id", "title", "description", "status", "priority", "type", "assigneeId"};

    private final TicketRepository ticketRepository;
    private final ProjectRepository projectRepository;
    private final TicketService ticketService;

    @Transactional(readOnly = true)
    public byte[] exportTickets(Long projectId) {
        projectRepository.findByIdAndDeletedFalse(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));

        List<Ticket> tickets = ticketRepository.findAllByProjectIdAndDeletedFalse(projectId);

        StringWriter sw = new StringWriter();
        try (CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.builder()
                .setHeader(HEADERS)
                .build())) {
            for (Ticket t : tickets) {
                printer.printRecord(
                        t.getId(),
                        t.getTitle(),
                        t.getDescription(),
                        t.getStatus().name(),
                        t.getPriority().name(),
                        t.getType().name(),
                        t.getAssignee() != null ? t.getAssignee().getId() : ""
                );
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate CSV", e);
        }

        return sw.toString().getBytes(StandardCharsets.UTF_8);
    }

    // Not @Transactional: each row's createTicket() runs in its own transaction
    // so a failing row does not roll back rows that already succeeded.
    public ImportSummaryResponse importTickets(Long projectId, MultipartFile file) {
        projectRepository.findByIdAndDeletedFalse(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));

        int created = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();

        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setTrim(true)
                     .build()
                     .parse(reader)) {

            for (CSVRecord record : parser) {
                try {
                    ticketService.createTicket(parseRecord(record, projectId));
                    created++;
                } catch (Exception e) {
                    failed++;
                    errors.add("Row " + record.getRecordNumber() + ": " + e.getMessage());
                }
            }

        } catch (IOException e) {
            throw new RuntimeException("Failed to parse CSV file", e);
        }

        return new ImportSummaryResponse(created, failed, errors);
    }

    private CreateTicketRequest parseRecord(CSVRecord record, Long projectId) {
        String title = record.get("title");
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Missing required field: title");
        }

        TicketStatus status = parseEnum(TicketStatus.class, record.get("status"), "status");
        TicketPriority priority = parseEnum(TicketPriority.class, record.get("priority"), "priority");
        TicketType type = parseEnum(TicketType.class, record.get("type"), "type");

        String assigneeIdStr = record.get("assigneeId");
        Long assigneeId = null;
        if (assigneeIdStr != null && !assigneeIdStr.isBlank()) {
            try {
                assigneeId = Long.parseLong(assigneeIdStr);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid assigneeId: " + assigneeIdStr);
            }
        }

        String description = record.get("description");

        CreateTicketRequest request = new CreateTicketRequest();
        request.setTitle(title);
        request.setDescription(description != null && !description.isBlank() ? description : null);
        request.setStatus(status);
        request.setPriority(priority);
        request.setType(type);
        request.setProjectId(projectId);
        request.setAssigneeId(assigneeId);
        return request;
    }

    private <T extends Enum<T>> T parseEnum(Class<T> type, String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required field: " + fieldName);
        }
        try {
            return Enum.valueOf(type, value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid " + fieldName + " value: " + value);
        }
    }
}
