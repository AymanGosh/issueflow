package com.att.tdp.issueflow.ticket;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    // Standard lookups
    List<Ticket> findAllByProjectIdAndDeletedFalse(Long projectId);

    Optional<Ticket> findByIdAndDeletedFalse(Long id);

    // Soft-deleted tickets (ADMIN restore)
    List<Ticket> findAllByProjectIdAndDeletedTrue(Long projectId);

    // Workload: count non-DONE tickets for a specific user in a project
    int countByAssigneeIdAndProjectIdAndStatusNotAndDeletedFalse(
            Long assigneeId, Long projectId, TicketStatus status);

    // Escalation: all overdue, non-DONE tickets that have a dueDate set
    List<Ticket> findAllByDeletedFalseAndStatusNotAndDueDateIsNotNullAndDueDateBefore(
            TicketStatus status, Instant now);

    // Workload endpoint: all DEVELOPERs with their open ticket count in a project,
    // sorted by count asc then by registration date asc (tie-break for auto-assignment)
    @Query(value = """
            SELECT u.id, u.username, COUNT(t.id) AS open_ticket_count
            FROM users u
            LEFT JOIN tickets t ON t.assignee_id = u.id
                AND t.project_id = :projectId
                AND t.status != 'DONE'
                AND t.deleted = false
            WHERE u.role = 'DEVELOPER'
            GROUP BY u.id, u.username, u.created_at
            ORDER BY open_ticket_count ASC, u.created_at ASC
            """, nativeQuery = true)
    List<Object[]> findWorkloadByProject(@Param("projectId") Long projectId);
}
