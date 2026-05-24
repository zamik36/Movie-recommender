package com.example.cinema.dto;

import com.example.cinema.entity.Movie;
import com.example.cinema.entity.MovieSource;
import java.util.Arrays;
import java.util.List;

public record MovieDto(
        Long id,
        Long movieId,
        MovieSource source,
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
        Long votes,
        String alternativeTitle,
        Integer matchScore,
        List<String> matchReasons
) {
    public static MovieDto from(Movie movie) {
        return from(movie, null, List.of());
    }

    public static MovieDto from(Movie movie, Integer matchScore, List<String> matchReasons) {
        List<String> genres = Arrays.stream(movie.getGenres().split("\\|"))
                .filter(value -> !value.isBlank())
                .toList();
        List<String> countries = splitValues(movie.getCountries());
        return new MovieDto(
                movie.getId(),
                movie.getId(),
                movie.getSource(),
                movie.getSourceMovieId(),
                movie.getTitle(),
                genres,
                movie.getPosterUrl(),
                movie.getDescription(),
                movie.getReleaseYear(),
                movie.getExternalRating(),
                countries,
                movie.getMovieLength(),
                movie.getAgeRating(),
                movie.getType(),
                movie.getVotes(),
                movie.getAlternativeTitle(),
                matchScore,
                matchReasons
        );
    }

    private static List<String> splitValues(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split("\\|"))
                .filter(item -> !item.isBlank())
                .toList();
    }
}
