package com.att.tdp.issueflow.auth.dto;

import com.att.tdp.issueflow.user.User;
import lombok.Getter;

@Getter
public class MeResponse {

    private final Long id;
    private final String username;
    private final String email;
    private final String role;

    private MeResponse(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.email = user.getEmail();
        this.role = user.getRole().name();
    }

    public static MeResponse from(User user) {
        return new MeResponse(user);
    }
}
