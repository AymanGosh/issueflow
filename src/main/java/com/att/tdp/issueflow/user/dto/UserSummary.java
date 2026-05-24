package com.att.tdp.issueflow.user.dto;

import com.att.tdp.issueflow.user.User;
import com.att.tdp.issueflow.user.UserRole;
import lombok.Getter;

@Getter
public class UserSummary {

    private final Long id;
    private final String username;
    private final String fullName;
    private final UserRole role;

    private UserSummary(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.fullName = user.getFullName();
        this.role = user.getRole();
    }

    public static UserSummary from(User user) {
        if (user == null) return null;
        return new UserSummary(user);
    }
}
