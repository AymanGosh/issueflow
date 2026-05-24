package com.att.tdp.issueflow.mention;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MentionRepository extends JpaRepository<Mention, Long> {

    List<Mention> findAllByCommentId(Long commentId);

    // Paginated mentions for a user, newest comment first
    Page<Mention> findAllByUserIdOrderByCommentCreatedAtDesc(Long userId, Pageable pageable);

    // Bulk-delete before re-evaluating mentions on comment update
    @Modifying
    @Query("DELETE FROM Mention m WHERE m.comment.id = :commentId")
    void deleteAllByCommentId(@Param("commentId") Long commentId);
}
