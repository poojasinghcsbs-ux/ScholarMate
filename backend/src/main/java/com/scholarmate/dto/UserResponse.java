package com.scholarmate.dto;

import com.scholarmate.entity.User;

/** What the API says about an account. Never includes the password hash. */
public class UserResponse {

    private Long id;
    private String fullName;
    private String email;
    private String role;

    public UserResponse() {
    }

    public UserResponse(Long id, String fullName, String email, String role) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
    }

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole().name());
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }
}
