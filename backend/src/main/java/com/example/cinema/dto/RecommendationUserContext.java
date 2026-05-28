package com.example.cinema.dto;

public record RecommendationUserContext(
        double meanRating,
        double ratingStd,
        double positiveShare,
        double historyDepth
) {
    public static RecommendationUserContext empty() {
        return new RecommendationUserContext(0.0, 0.0, 0.0, 0.0);
    }
}
