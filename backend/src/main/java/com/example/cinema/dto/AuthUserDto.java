package com.example.cinema.dto;

import com.example.cinema.entity.User;
import java.time.Instant;

public record AuthUserDto(Long id, String username, String email, Instant createdAt) {
    public static AuthUserDto from(User user) {
        return new AuthUserDto(user.getId(), user.getUsername(), user.getEmail(), user.getCreatedAt());
    }
}
