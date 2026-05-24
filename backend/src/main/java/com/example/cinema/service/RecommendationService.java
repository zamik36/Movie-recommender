package com.example.cinema.service;

import com.example.cinema.dto.MovieDto;
import com.example.cinema.dto.RecommendationItem;
import com.example.cinema.dto.RecommendationRequest;
import com.example.cinema.dto.RecommendationResponse;
import com.example.cinema.dto.TasteProfileDto;
import com.example.cinema.repository.RatingRepository;
import com.example.cinema.repository.WatchEventRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class RecommendationService {
    private static final String VIEWED_EVENT = "VIEWED";

    private final RatingRepository ratingRepository;
    private final WatchEventRepository watchEventRepository;
    private final PoiskKinoMovieService poiskKinoMovieService;
    private final TasteProfileService tasteProfileService;
    private final LstmFilterProfileService lstmFilterProfileService;
    private final int defaultTopK;

    public RecommendationService(
            RatingRepository ratingRepository,
            WatchEventRepository watchEventRepository,
            PoiskKinoMovieService poiskKinoMovieService,
            TasteProfileService tasteProfileService,
            LstmFilterProfileService lstmFilterProfileService,
            @Value("${app.recommendations.default-top-k}") int defaultTopK
    ) {
        this.ratingRepository = ratingRepository;
        this.watchEventRepository = watchEventRepository;
        this.poiskKinoMovieService = poiskKinoMovieService;
        this.tasteProfileService = tasteProfileService;
        this.lstmFilterProfileService = lstmFilterProfileService;
        this.defaultTopK = defaultTopK;
    }

    public RecommendationResponse recommend(Long userId, Integer requestedTopK) {
        return recommend(new RecommendationRequest(userId, requestedTopK, null, null, null, null, null, null, null, null));
    }

    public RecommendationResponse recommend(RecommendationRequest request) {
        Long userId = request.userId();
        Integer requestedTopK = request.topK();
        int topK = requestedTopK == null ? defaultTopK : requestedTopK;
        TasteProfileDto heuristicProfile = tasteProfileService.profile(userId);
        TasteProfileDto profile = lstmFilterProfileService.profile(userId, heuristicProfile, topK).orElse(heuristicProfile);
        String strategy = profile == heuristicProfile ? "heuristic_filter_profile" : "lstm_filter_profile";
        TasteProfileDto effectiveProfile = applyOverrides(profile, request);
        Set<Long> watched = watchedMovieIds(userId);
        PoiskKinoMovieService.CandidateResult candidates = poiskKinoMovieService.recommendedCandidates(effectiveProfile, topK, userId, watched);
        if (candidates.fallbackOnly()) {
            strategy = "popular_cached_fallback";
        }
        List<RecommendationItem> items = candidates.movies().stream()
                .map(movie -> toRecommendationItem(movie, effectiveProfile))
                .toList();
        return new RecommendationResponse(userId, strategy, effectiveProfile, items);
    }

    private Set<Long> watchedMovieIds(Long userId) {
        Set<Long> watched = new HashSet<>();
        ratingRepository.findByUserIdOrderByCreatedAtAsc(userId)
                .forEach(rating -> watched.add(rating.getMovie().getId()));
        watchEventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(userId, VIEWED_EVENT)
                .forEach(event -> watched.add(event.getMovie().getId()));
        return watched;
    }

    private static TasteProfileDto applyOverrides(TasteProfileDto profile, RecommendationRequest request) {
        boolean hasGenre = request.genre() != null && !request.genre().isBlank();
        boolean hasCountry = request.country() != null && !request.country().isBlank();
        if (!hasGenre && !hasCountry && request.yearFrom() == null && request.yearTo() == null
                && request.movieLengthFrom() == null && request.movieLengthTo() == null
                && request.minimumRating() == null && (request.type() == null || request.type().isBlank())) {
            return profile;
        }
        return new TasteProfileDto(
                hasGenre ? List.of(new com.example.cinema.dto.WeightedPreferenceDto(request.genre(), 1.0)) : profile.genres(),
                hasCountry ? List.of(new com.example.cinema.dto.WeightedPreferenceDto(request.country(), 1.0)) : profile.countries(),
                request.yearFrom() == null ? profile.yearFrom() : request.yearFrom(),
                request.yearTo() == null ? profile.yearTo() : request.yearTo(),
                request.movieLengthFrom() == null ? profile.movieLengthFrom() : request.movieLengthFrom(),
                request.movieLengthTo() == null ? profile.movieLengthTo() : request.movieLengthTo(),
                request.minimumRating() == null ? profile.minimumRating() : request.minimumRating(),
                request.type() == null || request.type().isBlank() ? profile.type() : request.type(),
                profile.reasons()
        );
    }

    private static RecommendationItem toRecommendationItem(MovieDto movie, TasteProfileDto profile) {
        double score = 0.35;
        for (String genre : movie.genres()) {
            score += profile.genres().stream()
                    .filter(preference -> preference.value().equalsIgnoreCase(genre))
                    .mapToDouble(preference -> preference.weight() * 0.35)
                    .sum();
        }
        for (String country : movie.countries()) {
            score += profile.countries().stream()
                    .filter(preference -> preference.value().equalsIgnoreCase(country))
                    .mapToDouble(preference -> preference.weight() * 0.2)
                    .sum();
        }
        if (movie.externalRating() != null && profile.minimumRating() != null && movie.externalRating() >= profile.minimumRating()) {
            score += 0.15;
        }
        if (movie.movieLength() != null && profile.movieLengthFrom() != null && profile.movieLengthTo() != null
                && movie.movieLength() >= profile.movieLengthFrom() && movie.movieLength() <= profile.movieLengthTo()) {
            score += 0.1;
        }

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
                (int) Math.round(Math.min(1.0, score) * 100),
                profile.reasons(),
                Math.min(1.0, score)
        );
    }
}
