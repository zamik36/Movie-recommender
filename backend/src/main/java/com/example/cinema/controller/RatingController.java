package com.example.cinema.controller;

import com.example.cinema.dto.RatingRequest;
import com.example.cinema.dto.RatingResponse;
import com.example.cinema.service.RatingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {
    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @PostMapping
    public RatingResponse rate(@Valid @RequestBody RatingRequest request) {
        return ratingService.rate(request);
    }
}
