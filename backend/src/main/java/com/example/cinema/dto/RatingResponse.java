package com.example.cinema.dto;

import java.time.Instant;

public record RatingResponse(Long id, Long userId, Long movieId, double rating, Instant createdAt) {
}
