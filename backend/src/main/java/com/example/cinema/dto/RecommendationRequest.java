package com.example.cinema.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RecommendationRequest(
        @NotNull Long userId,
        @Min(1) @Max(100) Integer topK,
        String genre,
        String country,
        Integer yearFrom,
        Integer yearTo,
        Integer movieLengthFrom,
        Integer movieLengthTo,
        Double minimumRating,
        String type
) {
}
