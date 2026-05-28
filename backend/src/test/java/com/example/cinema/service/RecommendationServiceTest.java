package com.example.cinema.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.cinema.dto.MovieDto;
import com.example.cinema.dto.RecommendationItem;
import com.example.cinema.dto.RecommendationRequest;
import com.example.cinema.dto.RecommendationUserContext;
import com.example.cinema.dto.TasteProfileDto;
import com.example.cinema.dto.WeightedPreferenceDto;
import com.example.cinema.entity.Movie;
import com.example.cinema.entity.MovieSource;
import com.example.cinema.entity.Rating;
import com.example.cinema.entity.User;
import com.example.cinema.repository.RatingRepository;
import com.example.cinema.repository.WatchEventRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RecommendationServiceTest {
    private final RatingRepository ratingRepository = mock(RatingRepository.class);
    private final WatchEventRepository watchEventRepository = mock(WatchEventRepository.class);
    private final PoiskKinoMovieService movieService = mock(PoiskKinoMovieService.class);
    private final TasteProfileService tasteProfileService = mock(TasteProfileService.class);
    private final LstmFilterProfileService lstmFilterProfileService = mock(LstmFilterProfileService.class);
    private final RecommendationRankingService rankingService = mock(RecommendationRankingService.class);
    private final RecommendationService service = new RecommendationService(
            ratingRepository,
            watchEventRepository,
            movieService,
            tasteProfileService,
            lstmFilterProfileService,
            rankingService,
            20
    );

    @Test
    void requestsExpandedCandidatePoolAndRanksFinalTopK() {
        TasteProfileDto heuristic = profile("Drama");
        TasteProfileDto lstm = profile("Sci-Fi");
        MovieDto candidate = movie(1L);
        RecommendationItem ranked = item(candidate, 0.9);
        when(tasteProfileService.profile(7L)).thenReturn(heuristic);
        when(lstmFilterProfileService.profile(7L, heuristic, 20)).thenReturn(Optional.of(lstm));
        when(ratingRepository.findByUserIdOrderByCreatedAtAsc(7L)).thenReturn(List.of());
        when(watchEventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(7L, "VIEWED")).thenReturn(List.of());
        when(movieService.recommendedCandidates(eq(lstm), eq(60), eq(7L), eq(Set.of())))
                .thenReturn(new PoiskKinoMovieService.CandidateResult(List.of(candidate), false));
        when(rankingService.rank(eq(List.of(candidate)), eq(lstm), any(RecommendationUserContext.class), eq(20))).thenReturn(List.of(ranked));

        var response = service.recommend(new RecommendationRequest(7L, 20, null, null, null, null, null, null, null, null));

        assertThat(response.strategy()).isEqualTo("lstm_ranked_pipeline");
        assertThat(response.recommendations()).containsExactly(ranked);
        verify(rankingService).rank(eq(List.of(candidate)), eq(lstm), any(RecommendationUserContext.class), eq(20));
    }

    @Test
    void passesWatchedMovieIdsToCandidateGeneration() {
        TasteProfileDto profile = profile("Drama");
        User user = new User("viewer", "viewer@example.com", "hash");
        Movie watched = mock(Movie.class);
        when(watched.getId()).thenReturn(42L);
        Rating rating = new Rating(user, watched, 5.0);
        when(tasteProfileService.profile(7L)).thenReturn(profile);
        when(lstmFilterProfileService.profile(7L, profile, 20)).thenReturn(Optional.empty());
        when(ratingRepository.findByUserIdOrderByCreatedAtAsc(7L)).thenReturn(List.of(rating));
        when(watchEventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(7L, "VIEWED")).thenReturn(List.of());
        when(movieService.recommendedCandidates(eq(profile), eq(60), eq(7L), any()))
                .thenReturn(new PoiskKinoMovieService.CandidateResult(List.of(), true));
        when(rankingService.rank(eq(List.of()), eq(profile), any(RecommendationUserContext.class), eq(20))).thenReturn(List.of());

        service.recommend(new RecommendationRequest(7L, 20, null, null, null, null, null, null, null, null));

        ArgumentCaptor<Set<Long>> excludedCaptor = ArgumentCaptor.forClass(Set.class);
        verify(movieService).recommendedCandidates(eq(profile), eq(60), eq(7L), excludedCaptor.capture());
        assertThat(excludedCaptor.getValue()).containsExactly(42L);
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

    private static MovieDto movie(Long id) {
        return new MovieDto(
                id,
                id,
                MovieSource.POISK_KINO,
                id,
                "Movie " + id,
                List.of("Drama"),
                "poster",
                "Description",
                2020,
                8.0,
                List.of("USA"),
                120,
                16,
                "movie",
                1_000L,
                null,
                null,
                List.of()
        );
    }

    private static RecommendationItem item(MovieDto movie, double score) {
        return new RecommendationItem(
                movie.movieId(),
                movie.source().name(),
                movie.sourceMovieId(),
                movie.title(),
                movie.genres(),
                movie.posterUrl(),
                movie.description(),
                movie.releaseYear(),
                movie.externalRating(),
                movie.countries(),
                movie.movieLength(),
                movie.ageRating(),
                movie.type(),
                (int) Math.round(score * 100),
                List.of("Похожий жанр"),
                score
        );
    }
}
