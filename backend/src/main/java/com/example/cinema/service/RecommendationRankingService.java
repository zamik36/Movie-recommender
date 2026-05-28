package com.example.cinema.service;

import com.example.cinema.dto.MovieDto;
import com.example.cinema.dto.RecommendationFeatureVector;
import com.example.cinema.dto.RecommendationItem;
import com.example.cinema.dto.RecommendationUserContext;
import com.example.cinema.dto.TasteProfileDto;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class RecommendationRankingService {
    private static final int MAX_CONSECUTIVE_PRIMARY_GENRE = 3;
    private static final int GENRE_COUNT = 19;
    private static final int MOVIE_QUALITY_INDEX = GENRE_COUNT * 2 + 1;
    private static final int MOVIE_POPULARITY_INDEX = GENRE_COUNT * 2 + 2;

    private final RecommendationFeatureExtractor featureExtractor;
    private final RecommendationRankingModel rankingModel;

    public RecommendationRankingService(
            RecommendationFeatureExtractor featureExtractor,
            RecommendationRankingModel rankingModel
    ) {
        this.featureExtractor = featureExtractor;
        this.rankingModel = rankingModel;
    }

    public boolean modelAvailable() {
        return rankingModel.available();
    }

    public List<RecommendationItem> rank(List<MovieDto> candidates, TasteProfileDto profile, RecommendationUserContext userContext, int topK) {
        List<RecommendationFeatureVector> features = featureExtractor.extract(candidates, profile, userContext);
        List<ScoredCandidate> scored = score(features);
        return diversify(scored, Math.max(1, topK)).stream()
                .map(ScoredCandidate::toItem)
                .toList();
    }

    private List<ScoredCandidate> score(List<RecommendationFeatureVector> features) {
        if (features.isEmpty()) {
            return List.of();
        }
        if (!rankingModel.available()) {
            return features.stream()
                    .map(feature -> new ScoredCandidate(feature, fallbackScore(feature)))
                    .sorted(ScoredCandidate.ORDERING)
                    .toList();
        }
        List<Double> scores = rankingModel.score(features);
        if (scores.size() != features.size()) {
            throw new IllegalStateException("Ranker returned " + scores.size() + " scores for " + features.size() + " candidates");
        }
        List<ScoredCandidate> scored = new ArrayList<>();
        for (int i = 0; i < features.size(); i++) {
            scored.add(new ScoredCandidate(features.get(i), scores.get(i)));
        }
        return scored.stream()
                .sorted(ScoredCandidate.ORDERING)
                .toList();
    }

    private static List<ScoredCandidate> diversify(List<ScoredCandidate> ranked, int topK) {
        List<ScoredCandidate> remaining = new ArrayList<>(ranked);
        List<ScoredCandidate> selected = new ArrayList<>();
        while (selected.size() < topK && !remaining.isEmpty()) {
            int index = firstDiverseIndex(remaining, selected);
            selected.add(remaining.remove(index));
        }
        return selected;
    }

    private static int firstDiverseIndex(List<ScoredCandidate> remaining, List<ScoredCandidate> selected) {
        for (int i = 0; i < remaining.size(); i++) {
            if (!createsGenreRun(selected, remaining.get(i))) {
                return i;
            }
        }
        return 0;
    }

    private static boolean createsGenreRun(List<ScoredCandidate> selected, ScoredCandidate candidate) {
        String genre = candidate.primaryGenre();
        if (genre.isBlank() || selected.size() < MAX_CONSECUTIVE_PRIMARY_GENRE) {
            return false;
        }
        for (int i = selected.size() - MAX_CONSECUTIVE_PRIMARY_GENRE; i < selected.size(); i++) {
            if (!genre.equalsIgnoreCase(selected.get(i).primaryGenre())) {
                return false;
            }
        }
        return true;
    }

    private static double fallbackScore(RecommendationFeatureVector featureVector) {
        float[] values = featureVector.values();
        double genreAffinity = 0.0;
        for (int i = 0; i < GENRE_COUNT; i++) {
            if (values[i + GENRE_COUNT] > 0.0f) {
                genreAffinity += values[i];
            }
        }
        genreAffinity = Math.min(1.0, genreAffinity);
        double quality = values[MOVIE_QUALITY_INDEX];
        double popularity = values[MOVIE_POPULARITY_INDEX];
        double recency = values[GENRE_COUNT * 2];
        return Math.max(0.0, Math.min(1.0, genreAffinity * 0.5 + quality * 0.25 + popularity * 0.15 + recency * 0.1));
    }

    private record ScoredCandidate(RecommendationFeatureVector featureVector, double modelScore) {
        private static final Comparator<ScoredCandidate> ORDERING = Comparator
                .comparingDouble(ScoredCandidate::modelScore).reversed()
                .thenComparing(candidate -> hasText(candidate.movie().posterUrl()), Comparator.reverseOrder())
                .thenComparing(candidate -> candidate.movie().externalRating() == null ? 0.0 : candidate.movie().externalRating(), Comparator.reverseOrder())
                .thenComparing(candidate -> hasText(candidate.movie().description()), Comparator.reverseOrder())
                .thenComparing(candidate -> candidate.movie().title());

        private MovieDto movie() {
            return featureVector.movie();
        }

        private RecommendationItem toItem() {
            MovieDto movie = movie();
            double score = Math.max(0.0, Math.min(1.0, modelScore));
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
                    reasons(featureVector),
                    score
            );
        }

        private String primaryGenre() {
            return movie().genres().isEmpty() ? "" : movie().genres().get(0);
        }
    }

    private static List<String> reasons(RecommendationFeatureVector featureVector) {
        float[] values = featureVector.values();
        List<String> reasons = new ArrayList<>();
        if (hasSharedGenreSignal(values)) {
            reasons.add("Похожий жанр");
        }
        if (values[MOVIE_QUALITY_INDEX] >= 0.7f) {
            reasons.add("Высокий рейтинг");
        }
        if (values[MOVIE_POPULARITY_INDEX] >= 0.55f) {
            reasons.add("Популярный выбор");
        }
        if (reasons.isEmpty()) {
            reasons.add("Подходит для вашей подборки");
        }
        return reasons.stream().limit(4).toList();
    }

    private static boolean hasSharedGenreSignal(float[] values) {
        for (int i = 0; i < GENRE_COUNT; i++) {
            if (values[i] > 0.0f && values[i + GENRE_COUNT] > 0.0f) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
