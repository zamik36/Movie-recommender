package com.example.cinema.controller;

import com.example.cinema.dto.MovieDto;
import com.example.cinema.security.AppUserPrincipal;
import com.example.cinema.security.UserAccessService;
import com.example.cinema.service.MovieService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/movies")
public class MovieController {
    private final MovieService movieService;
    private final UserAccessService userAccessService;

    public MovieController(MovieService movieService, UserAccessService userAccessService) {
        this.movieService = movieService;
        this.userAccessService = userAccessService;
    }

    @GetMapping
    public List<MovieDto> all(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) Integer yearFrom,
            @RequestParam(required = false) Integer yearTo,
            @RequestParam(required = false) Integer minLength,
            @RequestParam(required = false) Integer maxLength,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        if (query != null || genre != null || country != null || yearFrom != null || yearTo != null
                || minLength != null || maxLength != null || minRating != null) {
            return movieService.catalog(
                    query,
                    genre,
                    country,
                    yearFrom,
                    yearTo,
                    minLength,
                    maxLength,
                    minRating,
                    userAccessService.resolveCurrentUser(userId, principal)
            );
        }
        return movieService.findAll();
    }

    @GetMapping("/{movieId}")
    public MovieDto byId(@PathVariable Long movieId) {
        return movieService.findById(movieId);
    }

    @GetMapping("/search")
    public List<MovieDto> search(@RequestParam String query) {
        return movieService.search(query);
    }

    @GetMapping("/genre/{genre}")
    public List<MovieDto> byGenre(@PathVariable String genre) {
        return movieService.byGenre(genre);
    }
}
