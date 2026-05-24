package com.example.cinema.controller;

import com.example.cinema.dto.MovieDto;
import com.example.cinema.service.MovieService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/movies")
public class MovieController {
    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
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
            @RequestParam(required = false) Long userId
    ) {
        if (query != null || genre != null || country != null || yearFrom != null || yearTo != null
                || minLength != null || maxLength != null || minRating != null) {
            return movieService.catalog(query, genre, country, yearFrom, yearTo, minLength, maxLength, minRating, userId);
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
