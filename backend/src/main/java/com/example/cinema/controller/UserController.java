package com.example.cinema.controller;

import com.example.cinema.dto.MovieDto;
import com.example.cinema.dto.UserProfileDto;
import com.example.cinema.service.UserService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{id}/history")
    public List<MovieDto> history(@PathVariable Long id) {
        return userService.history(id);
    }

    @GetMapping("/{id}/profile")
    public UserProfileDto profile(@PathVariable Long id) {
        return userService.profile(id);
    }

    @GetMapping("/{id}/likes")
    public List<MovieDto> likes(@PathVariable Long id) {
        return userService.likedMovies(id);
    }

    @PostMapping("/{id}/likes/{movieId}")
    public MovieDto addLike(@PathVariable Long id, @PathVariable Long movieId) {
        return userService.addLikedMovie(id, movieId);
    }

    @DeleteMapping("/{id}/likes/{movieId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeLike(@PathVariable Long id, @PathVariable Long movieId) {
        userService.removeLikedMovie(id, movieId);
    }

    @GetMapping("/{id}/watchlist")
    public List<MovieDto> watchlist(@PathVariable Long id) {
        return userService.watchlist(id);
    }

    @PostMapping("/{id}/watchlist/{movieId}")
    public MovieDto addToWatchlist(@PathVariable Long id, @PathVariable Long movieId) {
        return userService.addToWatchlist(id, movieId);
    }

    @DeleteMapping("/{id}/watchlist/{movieId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFromWatchlist(@PathVariable Long id, @PathVariable Long movieId) {
        userService.removeFromWatchlist(id, movieId);
    }

    @GetMapping("/{id}/watch-history")
    public List<MovieDto> watchHistory(@PathVariable Long id) {
        return userService.watchHistory(id);
    }

    @PostMapping("/{id}/watch-history/{movieId}")
    public MovieDto recordWatch(@PathVariable Long id, @PathVariable Long movieId) {
        return userService.recordWatch(id, movieId);
    }
}
