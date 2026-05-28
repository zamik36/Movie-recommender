package com.example.cinema.service;

import com.example.cinema.dto.MovieDto;
import com.example.cinema.dto.RecommendationFeatureVector;
import com.example.cinema.dto.RecommendationUserContext;
import com.example.cinema.dto.TasteProfileDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class RecommendationFeatureExtractor {
    private static final List<String> GENRES = List.of(
            "Action",
            "Adventure",
            "Animation",
            "Children",
            "Comedy",
            "Crime",
            "Documentary",
            "Drama",
            "Fantasy",
            "Film-Noir",
            "Horror",
            "IMAX",
            "Musical",
            "Mystery",
            "Romance",
            "Sci-Fi",
            "Thriller",
            "War",
            "Western"
    );

    public static final List<String> FEATURE_NAMES = featureNames();

    public List<RecommendationFeatureVector> extract(List<MovieDto> candidates, TasteProfileDto profile, RecommendationUserContext userContext) {
        return candidates.stream()
                .distinct()
                .map(movie -> new RecommendationFeatureVector(movie, values(movie, profile, userContext)))
                .toList();
    }

    private static float[] values(MovieDto movie, TasteProfileDto profile, RecommendationUserContext userContext) {
        List<Float> values = new ArrayList<>(FEATURE_NAMES.size());
        for (String genre : GENRES) {
            values.add((float) profileGenreWeight(profile, genre));
        }
        for (String genre : GENRES) {
            values.add(hasGenre(movie, genre) ? 1.0f : 0.0f);
        }
        values.add((float) normalizeYear(movie.releaseYear()));
        values.add((float) normalizeRating(movie.externalRating()));
        values.add((float) normalizePopularity(movie.votes()));
        values.add((float) Math.min(1.0, movie.genres().size() / 5.0));
        values.add((float) clamp(userContext.meanRating() / 5.0, 0.0, 1.0));
        values.add((float) clamp(userContext.ratingStd() / 2.5, 0.0, 1.0));
        values.add((float) clamp(userContext.positiveShare(), 0.0, 1.0));
        values.add((float) clamp(userContext.historyDepth(), 0.0, 1.0));
        float[] result = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            result[i] = values.get(i);
        }
        return result;
    }

    private static List<String> featureNames() {
        List<String> names = new ArrayList<>();
        for (String genre : GENRES) {
            names.add("user_genre_" + genre);
        }
        for (String genre : GENRES) {
            names.add("movie_genre_" + genre);
        }
        names.addAll(List.of(
                "movie_release_year",
                "movie_quality_rating",
                "movie_popularity",
                "movie_genre_count",
                "user_mean_rating",
                "user_rating_std",
                "user_positive_share",
                "user_history_depth"
        ));
        return List.copyOf(names);
    }

    private static double profileGenreWeight(TasteProfileDto profile, String genre) {
        return profile.genres().stream()
                .filter(preference -> normalize(preference.value()).equals(normalize(genre)))
                .mapToDouble(preference -> preference.weight())
                .findFirst()
                .orElse(0.0);
    }

    private static boolean hasGenre(MovieDto movie, String genre) {
        return movie.genres().stream().anyMatch(value -> normalize(value).equals(normalize(genre)));
    }

    private static double normalizeYear(Integer year) {
        if (year == null) {
            return 0.0;
        }
        return clamp((year - 1900) / 130.0, 0.0, 1.0);
    }

    private static double normalizeRating(Double rating) {
        if (rating == null || rating <= 0) {
            return 0.0;
        }
        return clamp(rating / 10.0, 0.0, 1.0);
    }

    private static double normalizePopularity(Long votes) {
        if (votes == null || votes <= 0) {
            return 0.0;
        }
        return clamp(Math.log10(votes + 1.0) / 7.0, 0.0, 1.0);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
