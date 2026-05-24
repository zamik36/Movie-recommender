package com.example.cinema.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.cinema.dto.ExternalMovieDto;
import com.example.cinema.dto.MovieMatchDto;
import com.example.cinema.entity.Movie;
import com.example.cinema.entity.Rating;
import com.example.cinema.entity.User;
import com.example.cinema.repository.RatingRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExternalMovieMatchServiceTest {
    private final RatingRepository ratingRepository = mock(RatingRepository.class);
    private final ExternalMovieMatchService service = new ExternalMovieMatchService(ratingRepository);

    @Test
    void returnsPopularityBasedScoreForUserWithoutHistory() {
        ExternalMovieDto movie = externalMovie(List.of("Drama"), 8.0, 40.0);
        when(ratingRepository.findByUserIdOrderByCreatedAtAsc(1L)).thenReturn(List.of());

        MovieMatchDto match = service.match(1L, movie);

        assertThat(match.matchScore()).isBetween(30, 70);
        assertThat(match.matchReasons()).anyMatch(reason -> reason.contains("история оценок пока пуста"));
    }

    @Test
    void increasesScoreForMatchingGenresAndNeuralProfile() {
        User user = new User("viewer", "viewer@example.com", "hash");
        Movie favorite = new Movie(260L, "Star Wars", "Action|Adventure|Sci-Fi", "", "");
        Rating rating = new Rating(user, favorite, 5.0);
        ExternalMovieDto candidate = externalMovie(List.of("Action", "Sci-Fi"), 8.0, 60.0);
        when(ratingRepository.findByUserIdOrderByCreatedAtAsc(1L)).thenReturn(List.of(rating));

        MovieMatchDto match = service.match(1L, candidate);

        assertThat(match.matchScore()).isGreaterThanOrEqualTo(70);
        assertThat(match.matchReasons()).anyMatch(reason -> reason.contains("совпадают любимые жанры"));
    }

    private static ExternalMovieDto externalMovie(List<String> genres, double rating, double popularity) {
        return new ExternalMovieDto(
                123L,
                null,
                "External Movie",
                genres,
                "",
                "",
                2024,
                rating,
                List.of(),
                null,
                null,
                "movie",
                popularity,
                null,
                List.of()
        );
    }
}
