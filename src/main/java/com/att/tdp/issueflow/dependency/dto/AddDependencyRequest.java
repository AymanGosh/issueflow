package com.att.tdp.issueflow.dependency.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AddDependencyRequest {

    @NotNull
    private Long blockerId;
}
