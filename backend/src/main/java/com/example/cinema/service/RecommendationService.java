package com.example.cinema.service;

import com.example.cinema.dto.RecommendationRequest;
import com.example.cinema.dto.RecommendationResponse;
import com.example.cinema.dto.RecommendationUserContext;
import com.example.cinema.dto.TasteProfileDto;
import com.example.cinema.entity.Rating;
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
    private final RecommendationRankingService rankingService;
    private final int defaultTopK;

    public RecommendationService(
            RatingRepository ratingRepository,
            WatchEventRepository watchEventRepository,
            PoiskKinoMovieService poiskKinoMovieService,
            TasteProfileService tasteProfileService,
            LstmFilterProfileService lstmFilterProfileService,
            RecommendationRankingService rankingService,
            @Value("${app.recommendations.default-top-k}") int defaultTopK
    ) {
        this.ratingRepository = ratingRepository;
        this.watchEventRepository = watchEventRepository;
        this.poiskKinoMovieService = poiskKinoMovieService;
        this.tasteProfileService = tasteProfileService;
        this.lstmFilterProfileService = lstmFilterProfileService;
        this.rankingService = rankingService;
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
        String strategy = profile == heuristicProfile ? "heuristic_ranked_pipeline" : "lstm_ranked_pipeline";
        TasteProfileDto effectiveProfile = applyOverrides(profile, request);
        Set<Long> watched = watchedMovieIds(userId);
        RecommendationUserContext userContext = userContext(userId);
        int candidatePoolSize = candidatePoolSize(topK);
        PoiskKinoMovieService.CandidateResult candidates = poiskKinoMovieService.recommendedCandidates(effectiveProfile, candidatePoolSize, userId, watched);
        if (candidates.fallbackOnly()) {
            strategy = "popular_cached_fallback";
        }
        var items = rankingService.rank(candidates.movies(), effectiveProfile, userContext, topK);
        return new RecommendationResponse(userId, strategy, effectiveProfile, items);
    }

    private static int candidatePoolSize(int topK) {
        if (topK <= 3) {
            return 20;
        }
        return Math.min(75, Math.max(50, topK * 3));
    }

    private Set<Long> watchedMovieIds(Long userId) {
        Set<Long> watched = new HashSet<>();
        ratingRepository.findByUserIdOrderByCreatedAtAsc(userId)
                .forEach(rating -> watched.add(rating.getMovie().getId()));
        watchEventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(userId, VIEWED_EVENT)
                .forEach(event -> watched.add(event.getMovie().getId()));
        return watched;
    }

    private RecommendationUserContext userContext(Long userId) {
        List<Rating> ratings = ratingRepository.findByUserIdOrderByCreatedAtAsc(userId);
        if (ratings.isEmpty()) {
            return RecommendationUserContext.empty();
        }
        double mean = ratings.stream().mapToDouble(Rating::getRating).average().orElse(0.0);
        double variance = ratings.stream()
                .mapToDouble(rating -> Math.pow(rating.getRating() - mean, 2.0))
                .average()
                .orElse(0.0);
        double positiveShare = ratings.stream()
                .mapToDouble(rating -> rating.getRating() >= 4.0 ? 1.0 : 0.0)
                .average()
                .orElse(0.0);
        double historyDepth = Math.log10(ratings.size() + 1.0) / 4.0;
        return new RecommendationUserContext(mean, Math.sqrt(variance), positiveShare, historyDepth);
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

}
