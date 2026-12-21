package com.trustlens.dto;

import java.time.LocalDateTime;

public class UserProfileResponse {
    private Long id;
    private String name;
    private String email;
    private LocalDateTime createdAt;
    private long totalVerifications;

    public UserProfileResponse() {
    }

    public UserProfileResponse(Long id, String name, String email, LocalDateTime createdAt, long totalVerifications) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.createdAt = createdAt;
        this.totalVerifications = totalVerifications;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public long getTotalVerifications() {
        return totalVerifications;
    }
}
