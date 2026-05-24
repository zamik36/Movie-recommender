package com.example.cinema.dto;

import java.util.List;

public record MovieFeatureVector(
        Long movieId,
        List<String> genres,
        List<String> countries,
        Integer releaseYear,
        Integer movieLength,
        Double rating,
        Long votes,
        String type,
        double interactionWeight
) {
}
