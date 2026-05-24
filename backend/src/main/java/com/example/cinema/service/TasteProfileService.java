package com.example.cinema.service;

import com.example.cinema.dto.MovieFeatureVector;
import com.example.cinema.dto.TasteProfileDto;
import com.example.cinema.dto.WeightedPreferenceDto;
import com.example.cinema.entity.Movie;
import com.example.cinema.entity.MovieSource;
import com.example.cinema.entity.UserMovieListType;
import com.example.cinema.repository.RatingRepository;
import com.example.cinema.repository.UserMovieListItemRepository;
import com.example.cinema.repository.WatchEventRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class TasteProfileService {
    private static final String VIEWED_EVENT = "VIEWED";

    private final RatingRepository ratingRepository;
    private final WatchEventRepository watchEventRepository;
    private final UserMovieListItemRepository listItemRepository;

    public TasteProfileService(
            RatingRepository ratingRepository,
            WatchEventRepository watchEventRepository,
            UserMovieListItemRepository listItemRepository
    ) {
        this.ratingRepository = ratingRepository;
        this.watchEventRepository = watchEventRepository;
        this.listItemRepository = listItemRepository;
    }

    public TasteProfileDto profile(Long userId) {
        List<MovieFeatureVector> vectors = historyVectors(userId);
        if (vectors.isEmpty()) {
            return new TasteProfileDto(
                    List.of(),
                    List.of(),
                    2010,
                    null,
                    80,
                    180,
                    7.0,
                    "movie",
                    List.of("история пока пуста, используем популярные фильмы PoiskKino")
            );
        }

        Map<String, Double> genreWeights = new HashMap<>();
        Map<String, Double> countryWeights = new HashMap<>();
        double yearWeight = 0.0;
        double weightedYear = 0.0;
        double lengthWeight = 0.0;
        double weightedLength = 0.0;
        double ratingWeight = 0.0;
        double weightedRating = 0.0;

        for (MovieFeatureVector vector : vectors) {
            double weight = vector.interactionWeight();
            vector.genres().forEach(genre -> genreWeights.merge(genre, weight, Double::sum));
            vector.countries().forEach(country -> countryWeights.merge(country, weight, Double::sum));
            if (vector.releaseYear() != null) {
                weightedYear += vector.releaseYear() * weight;
                yearWeight += weight;
            }
            if (vector.movieLength() != null) {
                weightedLength += vector.movieLength() * weight;
                lengthWeight += weight;
            }
            if (vector.rating() != null) {
                weightedRating += vector.rating() * weight;
                ratingWeight += weight;
            }
        }

        Integer centerYear = yearWeight > 0 ? (int) Math.round(weightedYear / yearWeight) : null;
        Integer centerLength = lengthWeight > 0 ? (int) Math.round(weightedLength / lengthWeight) : null;
        Double minimumRating = ratingWeight > 0 ? Math.max(6.5, Math.min(8.5, weightedRating / ratingWeight - 0.4)) : 7.0;

        List<WeightedPreferenceDto> genres = topWeights(genreWeights, 4);
        List<WeightedPreferenceDto> countries = topWeights(countryWeights, 3);
        List<String> reasons = new ArrayList<>();
        if (!genres.isEmpty()) {
            reasons.add("любимые жанры: " + String.join(", ", genres.stream().map(WeightedPreferenceDto::value).toList()));
        }
        if (!countries.isEmpty()) {
            reasons.add("частые страны: " + String.join(", ", countries.stream().map(WeightedPreferenceDto::value).toList()));
        }

        return new TasteProfileDto(
                genres,
                countries,
                centerYear == null ? null : Math.max(1900, centerYear - 12),
                centerYear == null ? null : Math.min(2030, centerYear + 12),
                centerLength == null ? null : Math.max(40, centerLength - 30),
                centerLength == null ? null : Math.min(260, centerLength + 35),
                Math.round(minimumRating * 10.0) / 10.0,
                "movie",
                reasons.isEmpty() ? List.of("профиль построен по истории просмотров, лайкам и оценкам") : reasons
        );
    }

    public List<MovieFeatureVector> historyVectors(Long userId) {
        List<MovieFeatureVector> vectors = new ArrayList<>();
        ratingRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .filter(rating -> rating.getMovie().getSource() == MovieSource.POISK_KINO)
                .forEach(rating -> vectors.add(vector(rating.getMovie(), Math.max(1.0, rating.getRating()))));
        watchEventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(userId, VIEWED_EVENT).stream()
                .filter(event -> event.getMovie().getSource() == MovieSource.POISK_KINO)
                .forEach(event -> vectors.add(vector(event.getMovie(), 1.4)));
        listItemRepository.findByUserIdAndTypeOrderByCreatedAtDesc(userId, UserMovieListType.LIKED).stream()
                .filter(item -> item.getMovie().getSource() == MovieSource.POISK_KINO)
                .forEach(item -> vectors.add(vector(item.getMovie(), 3.5)));
        listItemRepository.findByUserIdAndTypeOrderByCreatedAtDesc(userId, UserMovieListType.WATCHLIST).stream()
                .filter(item -> item.getMovie().getSource() == MovieSource.POISK_KINO)
                .forEach(item -> vectors.add(vector(item.getMovie(), 1.8)));
        return vectors;
    }

    private static MovieFeatureVector vector(Movie movie, double weight) {
        return new MovieFeatureVector(
                movie.getId(),
                split(movie.getGenres()),
                split(movie.getCountries()),
                movie.getReleaseYear(),
                movie.getMovieLength(),
                movie.getExternalRating(),
                movie.getVotes(),
                movie.getType(),
                weight
        );
    }

    private static List<WeightedPreferenceDto> topWeights(Map<String, Double> weights, int limit) {
        double total = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total <= 0) {
            return List.of();
        }
        return weights.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder()))
                .limit(limit)
                .map(entry -> new WeightedPreferenceDto(entry.getKey(), Math.round(entry.getValue() / total * 1000.0) / 1000.0))
                .toList();
    }

    private static List<String> split(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(value.split("\\|"))
                .filter(item -> !item.isBlank())
                .toList();
    }
}
