package com.example.cinema.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.cinema.dto.MovieDto;
import com.example.cinema.dto.RecommendationFeatureVector;
import com.example.cinema.dto.RecommendationItem;
import com.example.cinema.dto.RecommendationUserContext;
import com.example.cinema.dto.TasteProfileDto;
import com.example.cinema.dto.WeightedPreferenceDto;
import com.example.cinema.entity.MovieSource;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecommendationRankingServiceTest {
    private final RecommendationFeatureExtractor featureExtractor = new RecommendationFeatureExtractor();

    @Test
    void modelScoresDefineRankingOrder() {
        RecommendationRankingService service = new RecommendationRankingService(
                featureExtractor,
                new FixedScoreRankingModel(List.of(0.20, 0.95))
        );
        TasteProfileDto profile = profile("Drama");
        MovieDto firstCandidate = movie(1L, "First candidate", List.of("Drama"));
        MovieDto secondCandidate = movie(2L, "Second candidate", List.of("Action"));

        List<RecommendationItem> ranked = service.rank(List.of(firstCandidate, secondCandidate), profile, RecommendationUserContext.empty(), 2);

        assertThat(ranked).extracting(RecommendationItem::movieId).containsExactly(2L, 1L);
        assertThat(ranked.get(0).score()).isEqualTo(0.95);
    }

    @Test
    void diversityAvoidsLongRunOfSamePrimaryGenreWhenAlternativeExists() {
        RecommendationRankingService service = new RecommendationRankingService(
                featureExtractor,
                new FixedScoreRankingModel(List.of(0.99, 0.98, 0.97, 0.96, 0.95))
        );
        TasteProfileDto profile = profile("Drama");
        List<MovieDto> candidates = List.of(
                movie(1L, "Drama 1", List.of("Drama")),
                movie(2L, "Drama 2", List.of("Drama")),
                movie(3L, "Drama 3", List.of("Drama")),
                movie(4L, "Drama 4", List.of("Drama")),
                movie(5L, "Comedy", List.of("Comedy"))
        );

        List<RecommendationItem> ranked = service.rank(candidates, profile, RecommendationUserContext.empty(), 5);

        assertThat(ranked.subList(0, 4))
                .extracting(item -> item.genres().get(0))
                .contains("Comedy");
    }

    @Test
    void fallsBackToHeuristicRankingWhenModelIsUnavailable() {
        RecommendationRankingService service = new RecommendationRankingService(
                featureExtractor,
                new UnavailableRankingModel()
        );
        TasteProfileDto profile = profile("Drama");
        MovieDto drama = movie(1L, "Drama match", List.of("Drama"));
        MovieDto action = movie(2L, "Action candidate", List.of("Action"));

        List<RecommendationItem> ranked = service.rank(List.of(action, drama), profile, RecommendationUserContext.empty(), 2);

        assertThat(ranked).extracting(RecommendationItem::movieId).containsExactly(1L, 2L);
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

    private static MovieDto movie(Long id, String title, List<String> genres) {
        return new MovieDto(
                id,
                id,
                MovieSource.POISK_KINO,
                id,
                title,
                genres,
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

    private record FixedScoreRankingModel(List<Double> scores) implements RecommendationRankingModel {
        @Override
        public boolean available() {
            return true;
        }

        @Override
        public List<Double> score(List<RecommendationFeatureVector> features) {
            return scores;
        }
    }

    private static class UnavailableRankingModel implements RecommendationRankingModel {
        @Override
        public boolean available() {
            return false;
        }

        @Override
        public List<Double> score(List<RecommendationFeatureVector> features) {
            return List.of();
        }
    }
}
