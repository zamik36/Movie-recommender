package com.example.cinema.dto;

import java.util.List;

public record RecommendationResponse(
        Long userId,
        String strategy,
        TasteProfileDto tasteProfile,
        List<RecommendationItem> recommendations
) {
}
