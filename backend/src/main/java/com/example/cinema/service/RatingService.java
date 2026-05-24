package com.example.cinema.service;

import com.example.cinema.dto.RatingRequest;
import com.example.cinema.dto.RatingResponse;
import com.example.cinema.entity.Movie;
import com.example.cinema.entity.Rating;
import com.example.cinema.entity.User;
import com.example.cinema.entity.WatchEvent;
import com.example.cinema.repository.MovieRepository;
import com.example.cinema.repository.RatingRepository;
import com.example.cinema.repository.UserRepository;
import com.example.cinema.repository.WatchEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RatingService {
    private final RatingRepository ratingRepository;
    private final WatchEventRepository watchEventRepository;
    private final UserRepository userRepository;
    private final MovieRepository movieRepository;

    public RatingService(
            RatingRepository ratingRepository,
            WatchEventRepository watchEventRepository,
            UserRepository userRepository,
            MovieRepository movieRepository
    ) {
        this.ratingRepository = ratingRepository;
        this.watchEventRepository = watchEventRepository;
        this.userRepository = userRepository;
        this.movieRepository = movieRepository;
    }

    @Transactional
    public RatingResponse rate(RatingRequest request) {
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден: " + request.userId()));
        Movie movie = movieRepository.findById(request.movieId())
                .orElseThrow(() -> new IllegalArgumentException("Фильм не найден: " + request.movieId()));
        Rating rating = ratingRepository.save(new Rating(user, movie, request.rating()));
        watchEventRepository.save(new WatchEvent(user, movie, "RATED"));
        return new RatingResponse(
                rating.getId(),
                user.getId(),
                movie.getId(),
                rating.getRating(),
                rating.getCreatedAt()
        );
    }
}
