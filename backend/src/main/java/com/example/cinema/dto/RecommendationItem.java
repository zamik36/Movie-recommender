package com.example.cinema.dto;

import java.util.List;

public record RecommendationItem(
        Long movieId,
        String source,
        Long sourceMovieId,
        String title,
        List<String> genres,
        String posterUrl,
        String description,
        Integer releaseYear,
        Double externalRating,
        List<String> countries,
        Integer movieLength,
        Integer ageRating,
        String type,
        Integer matchScore,
        List<String> matchReasons,
        double score
) {
}
