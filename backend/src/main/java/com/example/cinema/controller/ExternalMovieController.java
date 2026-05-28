package com.example.cinema.controller;

import com.example.cinema.dto.ExternalMovieDto;
import com.example.cinema.dto.ExternalMovieSearchResponse;
import com.example.cinema.dto.MovieDto;
import com.example.cinema.dto.MovieMatchDto;
import com.example.cinema.security.AppUserPrincipal;
import com.example.cinema.security.UserAccessService;
import com.example.cinema.service.PoiskKinoMovieService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    private final UserAccessService userAccessService;

    public ExternalMovieController(
            PoiskKinoMovieService poiskKinoMovieService,
            UserAccessService userAccessService
    ) {
        this.poiskKinoMovieService = poiskKinoMovieService;
        this.userAccessService = userAccessService;
    }

    @GetMapping("/search")
    public ExternalMovieSearchResponse search(
            @RequestParam String query,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        return poiskKinoMovieService.search(query, page, userAccessService.resolveCurrentUser(userId, principal));
    }

    @GetMapping("/{externalMovieId}")
    public ExternalMovieDto details(
            @PathVariable Long externalMovieId,
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        return poiskKinoMovieService.details(externalMovieId, userAccessService.resolveCurrentUser(userId, principal));
    }

    @PostMapping("/{externalMovieId}/import")
    public MovieDto importMovie(
            @PathVariable Long externalMovieId,
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        return poiskKinoMovieService.importMovie(externalMovieId, userAccessService.resolveCurrentUser(userId, principal));
    }

    @GetMapping("/{externalMovieId}/match")
    public MovieMatchDto match(
            @PathVariable Long externalMovieId,
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        return poiskKinoMovieService.match(externalMovieId, userAccessService.resolveCurrentUser(userId, principal));
    }
}
