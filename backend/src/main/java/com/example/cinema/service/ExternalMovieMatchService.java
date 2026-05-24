package com.example.cinema.service;

import com.example.cinema.dto.ExternalMovieDto;
import com.example.cinema.dto.MovieMatchDto;
import com.example.cinema.entity.Rating;
import com.example.cinema.repository.RatingRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ExternalMovieMatchService {
    private final RatingRepository ratingRepository;

    public ExternalMovieMatchService(RatingRepository ratingRepository) {
        this.ratingRepository = ratingRepository;
    }

    public MovieMatchDto match(Long userId, ExternalMovieDto movie) {
        List<String> candidateGenres = movie.genres() == null ? List.of() : movie.genres();
        List<String> reasons = new ArrayList<>();
        double score = 18.0;

        if (candidateGenres.isEmpty()) {
            reasons.add("у фильма нет жанровых данных");
        }

        List<Rating> ratings = userId == null ? List.of() : ratingRepository.findByUserIdOrderByCreatedAtAsc(userId);
        if (ratings.isEmpty()) {
            reasons.add("история оценок пока пуста, поэтому учитываем популярность и рейтинг PoiskKino");
        } else {
            Map<String, Double> genreWeights = new HashMap<>();
            for (Rating rating : ratings) {
                double weight = Math.max(0.2, rating.getRating() / 5.0);
                for (String genre : splitGenres(rating.getMovie().getGenres())) {
                    genreWeights.merge(genre, weight, Double::sum);
                }
            }
            double maxWeight = genreWeights.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
            double genreScore = candidateGenres.stream()
                    .mapToDouble(genre -> genreWeights.getOrDefault(genre, 0.0) / maxWeight)
                    .average()
                    .orElse(0.0);
            score += genreScore * 45.0;

            List<String> matchedGenres = candidateGenres.stream()
                    .filter(genreWeights::containsKey)
                    .limit(3)
                    .toList();
            if (!matchedGenres.isEmpty()) {
                reasons.add("совпадают любимые жанры: " + String.join(", ", matchedGenres));
            }

            score += Math.min(10.0, matchedGenres.size() * 3.5);
        }

        if (movie.externalRating() != null && movie.externalRating() > 0) {
            score += Math.min(20.0, movie.externalRating() * 2.0);
            if (movie.externalRating() >= 7.0) {
                reasons.add("высокий рейтинг PoiskKino");
            }
        }
        if (movie.popularity() != null && movie.popularity() > 0) {
            score += Math.min(12.0, Math.log10(movie.popularity() + 1.0) * 6.0);
            if (movie.popularity() >= 30.0) {
                reasons.add("фильм заметен в базе PoiskKino");
            }
        }

        if (reasons.isEmpty()) {
            reasons.add("совпадение рассчитано по жанрам и внешним метрикам");
        }
        return new MovieMatchDto((int) Math.round(Math.max(0.0, Math.min(100.0, score))), reasons);
    }

    private static List<String> splitGenres(String genres) {
        if (genres == null || genres.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(genres.split("\\|"))
                .filter(value -> !value.isBlank())
                .toList();
    }
}
