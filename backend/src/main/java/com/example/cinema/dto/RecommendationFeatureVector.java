package com.example.cinema.dto;

public record RecommendationFeatureVector(
        MovieDto movie,
        float[] values
) {
}
