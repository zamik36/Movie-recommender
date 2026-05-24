package com.example.cinema.controller;

import com.example.cinema.dto.ExternalMovieDto;
import com.example.cinema.dto.ExternalMovieSearchResponse;
import com.example.cinema.dto.MovieDto;
import com.example.cinema.dto.MovieMatchDto;
import com.example.cinema.service.PoiskKinoMovieService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/external/movies")
public class ExternalMovieController {
    private final PoiskKinoMovieService poiskKinoMovieService;

    public ExternalMovieController(PoiskKinoMovieService poiskKinoMovieService) {
        this.poiskKinoMovieService = poiskKinoMovieService;
    }

    @GetMapping("/search")
    public ExternalMovieSearchResponse search(
            @RequestParam String query,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) Long userId
    ) {
        return poiskKinoMovieService.search(query, page, userId);
    }

    @GetMapping("/{externalMovieId}")
    public ExternalMovieDto details(
            @PathVariable Long externalMovieId,
            @RequestParam(required = false) Long userId
    ) {
        return poiskKinoMovieService.details(externalMovieId, userId);
    }

    @PostMapping("/{externalMovieId}/import")
    public MovieDto importMovie(
            @PathVariable Long externalMovieId,
            @RequestParam(required = false) Long userId
    ) {
        return poiskKinoMovieService.importMovie(externalMovieId, userId);
    }

    @GetMapping("/{externalMovieId}/match")
    public MovieMatchDto match(
            @PathVariable Long externalMovieId,
            @RequestParam(required = false) Long userId
    ) {
        return poiskKinoMovieService.match(externalMovieId, userId);
    }
}
