package com.example.cinema.dto;

import java.util.List;

public record ExternalMovieDto(
        Long externalMovieId,
        Long importedMovieId,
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
        Double popularity,
        Integer matchScore,
        List<String> matchReasons
) {
}
