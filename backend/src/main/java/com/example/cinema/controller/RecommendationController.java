package com.example.cinema.controller;

import com.example.cinema.dto.RecommendationRequest;
import com.example.cinema.dto.RecommendationResponse;
import com.example.cinema.security.AppUserPrincipal;
import com.example.cinema.security.UserAccessService;
import com.example.cinema.service.RecommendationService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {
    private final RecommendationService recommendationService;
    private final UserAccessService userAccessService;

    public RecommendationController(
            RecommendationService recommendationService,
            UserAccessService userAccessService
    ) {
        this.recommendationService = recommendationService;
        this.userAccessService = userAccessService;
    }

    @PostMapping
    public RecommendationResponse recommend(
            @Valid @RequestBody RecommendationRequest request,
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        userAccessService.requireCurrentUser(request.userId(), principal);
        return recommendationService.recommend(request);
    }

    @GetMapping("/{userId}")
    public RecommendationResponse recommendForUser(
            @PathVariable Long userId,
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        userAccessService.requireCurrentUser(userId, principal);
        return recommendationService.recommend(userId, null);
    }
}
