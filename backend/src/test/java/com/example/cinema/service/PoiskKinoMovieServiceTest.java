package com.example.cinema.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.cinema.dto.TasteProfileDto;
import com.example.cinema.dto.WeightedPreferenceDto;
import com.example.cinema.entity.Movie;
import com.example.cinema.entity.MovieSource;
import com.example.cinema.repository.MovieRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class PoiskKinoMovieServiceTest {
    private final MovieRepository movieRepository = mock(MovieRepository.class);
    private final ExternalMovieMatchService matchService = mock(ExternalMovieMatchService.class);
    private final ExternalMovieCacheService cacheService = mock(ExternalMovieCacheService.class);
    private final ExternalQueryCacheService queryCacheService = mock(ExternalQueryCacheService.class);
    private final ExternalApiUsageService apiUsageService = mock(ExternalApiUsageService.class);
    private final PoiskKinoMovieService service = new PoiskKinoMovieService(
            movieRepository,
            matchService,
            cacheService,
            queryCacheService,
            apiUsageService,
            "",
            "https://example.invalid"
    );

    @Test
    void usesCachedCandidatesWithoutExternalCallWhenEnoughMoviesExist() {
        List<Movie> cached = movies(20, "Drama", 8.0);
        when(movieRepository.findBySourceOrderByLastSyncedAtDesc(MovieSource.POISK_KINO)).thenReturn(cached);
        cached.forEach(movie -> when(movieRepository.findById(movie.getId())).thenReturn(Optional.of(movie)));

        PoiskKinoMovieService.CandidateResult result = service.recommendedCandidates(profile("Drama"), 20, 7L, Set.of());

        assertThat(result.movies()).hasSize(20);
        assertThat(result.fallbackOnly()).isFalse();
        verify(apiUsageService, never()).recordBeforeCall(any(), any(), any());
    }

    @Test
    void fallsBackToPopularCachedMoviesWhenFilteredCandidatesAreEmpty() {
        List<Movie> popular = movies(20, "Comedy", 7.5);
        when(movieRepository.findBySourceOrderByLastSyncedAtDesc(MovieSource.POISK_KINO)).thenReturn(List.of());
        when(movieRepository.findPopularMovies(MovieSource.POISK_KINO)).thenReturn(popular);

        PoiskKinoMovieService.CandidateResult result = service.recommendedCandidates(profile("Drama"), 20, 7L, Set.of());

        assertThat(result.movies()).hasSize(20);
        assertThat(result.fallbackOnly()).isTrue();
        verify(apiUsageService, never()).recordBeforeCall(any(), any(), any());
    }

    private static TasteProfileDto profile(String genre) {
        return new TasteProfileDto(
                List.of(new WeightedPreferenceDto(genre, 1.0)),
                List.of(),
                2010,
                2025,
                80,
                180,
                7.0,
                "movie",
                List.of()
        );
    }

    private static List<Movie> movies(int count, String genre, double rating) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(index -> movie((long) index, genre, rating, 100_000L - index))
                .toList();
    }

    private static Movie movie(Long id, String genre, double rating, long votes) {
        Movie movie = new Movie(
                -10_000_000_000L - id,
                MovieSource.POISK_KINO,
                id,
                "Movie " + id,
                genre,
                "poster",
                "Description",
                2020,
                rating,
                "USA",
                120,
                16,
                "movie",
                votes,
                null,
                Instant.now()
        );
        ReflectionTestUtils.setField(movie, "id", id);
        return movie;
    }
}
