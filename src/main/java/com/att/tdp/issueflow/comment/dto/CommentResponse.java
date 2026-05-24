package com.att.tdp.issueflow.comment.dto;

import com.att.tdp.issueflow.comment.Comment;
import com.att.tdp.issueflow.user.dto.UserSummary;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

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
    private final List<UserSummary> mentionedUsers;

    private CommentResponse(Comment comment) {
        this.id = comment.getId();
        this.content = comment.getContent();
        this.authorId = comment.getAuthor().getId();
        this.authorUsername = comment.getAuthor().getUsername();
        this.ticketId = comment.getTicket().getId();
        this.version = comment.getVersion();
        this.createdAt = comment.getCreatedAt();
        this.updatedAt = comment.getUpdatedAt();
        this.mentionedUsers = comment.getMentions().stream()
                .map(m -> UserSummary.from(m.getUser()))
                .toList();
    }

    public static CommentResponse from(Comment comment) {
        return new CommentResponse(comment);
    }
}
