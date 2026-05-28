package com.example.cinema.controller;

import com.example.cinema.dto.RatingRequest;
import com.example.cinema.dto.RatingResponse;
import com.example.cinema.security.AppUserPrincipal;
import com.example.cinema.security.UserAccessService;
import com.example.cinema.service.RatingService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {
    private final RatingService ratingService;
    private final UserAccessService userAccessService;

    public RatingController(RatingService ratingService, UserAccessService userAccessService) {
        this.ratingService = ratingService;
        this.userAccessService = userAccessService;
    }

    @PostMapping
    public RatingResponse rate(
            @Valid @RequestBody RatingRequest request,
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        userAccessService.requireCurrentUser(request.userId(), principal);
        return ratingService.rate(request);
    }
}
