package com.att.tdp.issueflow.dependency;

import com.att.tdp.issueflow.ticket.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TicketDependencyRepository extends JpaRepository<TicketDependency, Long> {

    List<TicketDependency> findAllByTicketId(Long ticketId);

    boolean existsByTicketIdAndBlockedById(Long ticketId, Long blockedById);

    // Guard for DONE transition: true if any blocker is not yet DONE
    boolean existsByTicketIdAndBlockedByStatusNot(Long ticketId, TicketStatus status);

    @Modifying
    @Query("DELETE FROM TicketDependency td WHERE td.ticket.id = :ticketId AND td.blockedBy.id = :blockedById")
    void deleteByTicketIdAndBlockedById(
            @Param("ticketId") Long ticketId,
            @Param("blockedById") Long blockedById);
}
