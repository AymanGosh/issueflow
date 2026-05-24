package com.att.tdp.issueflow.project.dto;

import com.att.tdp.issueflow.project.Project;
import lombok.Getter;

import java.time.Instant;

@Getter
public class ProjectResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final Long ownerId;
    private final String ownerUsername;
    private final Instant createdAt;
    private final Instant updatedAt;

    private ProjectResponse(Project project) {
        this.id = project.getId();
        this.name = project.getName();
        this.description = project.getDescription();
        this.ownerId = project.getOwner().getId();
        this.ownerUsername = project.getOwner().getUsername();
        this.createdAt = project.getCreatedAt();
        this.updatedAt = project.getUpdatedAt();
    }

    public static ProjectResponse from(Project project) {
        return new ProjectResponse(project);
    }
}
