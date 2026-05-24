package com.att.tdp.issueflow.auth.dto;

import com.att.tdp.issueflow.user.User;
import lombok.Getter;

@Getter
public class LoginResponse {

    private final String token;
    private final String type = "Bearer";
    private final Long id;
    private final String username;
    private final String email;
    private final String role;

    public LoginResponse(String token, User user) {
        this.token = token;
        this.id = user.getId();
        this.username = user.getUsername();
        this.email = user.getEmail();
        this.role = user.getRole().name();
    }
}
