package com.example.cinema.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.cinema.dto.MovieDto;
import com.example.cinema.dto.RecommendationUserContext;
import com.example.cinema.dto.TasteProfileDto;
import com.example.cinema.dto.WeightedPreferenceDto;
import com.example.cinema.entity.MovieSource;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecommendationFeatureExtractorTest {
    private final RecommendationFeatureExtractor extractor = new RecommendationFeatureExtractor();

    @Test
    void extractsStableModelFeatureVector() {
        TasteProfileDto profile = new TasteProfileDto(
                List.of(new WeightedPreferenceDto("Drama", 1.0)),
                List.of(),
                2010,
                2025,
                80,
                180,
                7.0,
                "movie",
                List.of()
        );

        var features = extractor.extract(List.of(movie()), profile, new RecommendationUserContext(4.0, 0.5, 0.8, 0.4)).get(0);

        assertThat(RecommendationFeatureExtractor.FEATURE_NAMES).hasSize(46);
        assertThat(RecommendationFeatureExtractor.FEATURE_NAMES.get(0)).isEqualTo("user_genre_Action");
        assertThat(RecommendationFeatureExtractor.FEATURE_NAMES.get(7)).isEqualTo("user_genre_Drama");
        assertThat(RecommendationFeatureExtractor.FEATURE_NAMES.get(26)).isEqualTo("movie_genre_Drama");
        assertThat(RecommendationFeatureExtractor.FEATURE_NAMES.get(38)).isEqualTo("movie_release_year");
        assertThat(features.values()).hasSize(RecommendationFeatureExtractor.FEATURE_NAMES.size());
        assertThat(features.values()[7]).isEqualTo(1.0f);
        assertThat(features.values()[26]).isEqualTo(1.0f);
        assertThat(features.values()[42]).isEqualTo(0.8f);
    }

    private static MovieDto movie() {
        return new MovieDto(
                1L,
                1L,
                MovieSource.POISK_KINO,
                1L,
                "Movie",
                List.of("Drama"),
                "poster",
                "Description",
                2020,
                8.0,
                List.of("USA"),
                120,
                16,
                "movie",
                10_000L,
                null,
                null,
                List.of()
        );
    }
}
