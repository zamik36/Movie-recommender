package com.example.cinema.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RatingRequest(
        @NotNull Long userId,
        @NotNull Long movieId,
        @Min(0) @Max(5) double rating
) {
}
