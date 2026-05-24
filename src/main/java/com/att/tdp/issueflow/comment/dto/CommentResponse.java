package com.att.tdp.issueflow.comment.dto;

import com.att.tdp.issueflow.comment.Comment;
import lombok.Getter;

import java.time.Instant;

@Getter
public class CommentResponse {

    private final Long id;
    private final String content;
    private final Long authorId;
    private final String authorUsername;
    private final Long ticketId;
    private final Long version;
    private final Instant createdAt;
    private final Instant updatedAt;

    private CommentResponse(Comment comment) {
        this.id = comment.getId();
        this.content = comment.getContent();
        this.authorId = comment.getAuthor().getId();
        this.authorUsername = comment.getAuthor().getUsername();
        this.ticketId = comment.getTicket().getId();
        this.version = comment.getVersion();
        this.createdAt = comment.getCreatedAt();
        this.updatedAt = comment.getUpdatedAt();
    }

    public static CommentResponse from(Comment comment) {
        return new CommentResponse(comment);
    }
}
