package com.example.cinema.service;

import com.example.cinema.dto.AuthUserDto;
import com.example.cinema.dto.GenrePreferenceDto;
import com.example.cinema.dto.MovieDto;
import com.example.cinema.dto.UserProfileDto;
import com.example.cinema.entity.Movie;
import com.example.cinema.entity.MovieSource;
import com.example.cinema.entity.User;
import com.example.cinema.entity.UserMovieListItem;
import com.example.cinema.entity.UserMovieListType;
import com.example.cinema.entity.WatchEvent;
import com.example.cinema.repository.MovieRepository;
import com.example.cinema.repository.RatingRepository;
import com.example.cinema.repository.UserMovieListItemRepository;
import com.example.cinema.repository.UserRepository;
import com.example.cinema.repository.WatchEventRepository;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private static final String VIEWED_EVENT = "VIEWED";

    private final UserRepository userRepository;
    private final RatingRepository ratingRepository;
    private final WatchEventRepository watchEventRepository;
    private final UserMovieListItemRepository listItemRepository;
    private final MovieRepository movieRepository;

    public UserService(
            UserRepository userRepository,
            RatingRepository ratingRepository,
            WatchEventRepository watchEventRepository,
            UserMovieListItemRepository listItemRepository,
            MovieRepository movieRepository
    ) {
        this.userRepository = userRepository;
        this.ratingRepository = ratingRepository;
        this.watchEventRepository = watchEventRepository;
        this.listItemRepository = listItemRepository;
        this.movieRepository = movieRepository;
    }

    public User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден: " + id));
    }

    public List<MovieDto> history(Long userId) {
        getUser(userId);
        return ratingRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .filter(rating -> rating.getMovie().getSource() == MovieSource.POISK_KINO)
                .map(rating -> MovieDto.from(rating.getMovie()))
                .toList();
    }

    public List<MovieDto> watchHistory(Long userId) {
        getUser(userId);
        return watchEventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(userId, VIEWED_EVENT).stream()
                .filter(event -> event.getMovie().getSource() == MovieSource.POISK_KINO)
                .map(event -> MovieDto.from(event.getMovie()))
                .toList();
    }

    @Transactional
    public MovieDto recordWatch(Long userId, Long movieId) {
        User user = getUser(userId);
        Movie movie = getMovie(movieId);
        watchEventRepository.save(new WatchEvent(user, movie, VIEWED_EVENT));
        return MovieDto.from(movie);
    }

    public List<MovieDto> likedMovies(Long userId) {
        return moviesInList(userId, UserMovieListType.LIKED);
    }

    public List<MovieDto> watchlist(Long userId) {
        return moviesInList(userId, UserMovieListType.WATCHLIST);
    }

    @Transactional
    public MovieDto addLikedMovie(Long userId, Long movieId) {
        return addToList(userId, movieId, UserMovieListType.LIKED);
    }

    @Transactional
    public void removeLikedMovie(Long userId, Long movieId) {
        removeFromList(userId, movieId, UserMovieListType.LIKED);
    }

    @Transactional
    public MovieDto addToWatchlist(Long userId, Long movieId) {
        return addToList(userId, movieId, UserMovieListType.WATCHLIST);
    }

    @Transactional
    public void removeFromWatchlist(Long userId, Long movieId) {
        removeFromList(userId, movieId, UserMovieListType.WATCHLIST);
    }

    public UserProfileDto profile(Long userId) {
        User user = getUser(userId);
        List<MovieDto> recentHistory = watchHistory(userId).stream().limit(6).toList();
        return new UserProfileDto(
                AuthUserDto.from(user),
                watchEventRepository.countByUserIdAndEventType(userId, VIEWED_EVENT),
                ratingRepository.countByUserId(userId),
                listItemRepository.countByUserIdAndType(userId, UserMovieListType.LIKED),
                listItemRepository.countByUserIdAndType(userId, UserMovieListType.WATCHLIST),
                tasteProfile(userId),
                recentHistory
        );
    }

    private List<MovieDto> moviesInList(Long userId, UserMovieListType type) {
        getUser(userId);
        return listItemRepository.findByUserIdAndTypeOrderByCreatedAtDesc(userId, type).stream()
                .filter(item -> item.getMovie().getSource() == MovieSource.POISK_KINO)
                .map(item -> MovieDto.from(item.getMovie()))
                .toList();
    }

    private MovieDto addToList(Long userId, Long movieId, UserMovieListType type) {
        User user = getUser(userId);
        Movie movie = getMovie(movieId);
        if (!listItemRepository.existsByUserIdAndMovieIdAndType(userId, movieId, type)) {
            listItemRepository.save(new UserMovieListItem(user, movie, type));
        }
        return MovieDto.from(movie);
    }

    private void removeFromList(Long userId, Long movieId, UserMovieListType type) {
        listItemRepository.findByUserIdAndMovieIdAndType(userId, movieId, type)
                .ifPresent(listItemRepository::delete);
    }

    private Movie getMovie(Long movieId) {
        return movieRepository.findById(movieId)
                .orElseThrow(() -> new IllegalArgumentException("Фильм не найден: " + movieId));
    }

    private List<GenrePreferenceDto> tasteProfile(Long userId) {
        Map<String, Long> counts = new HashMap<>();
        ratingRepository.findByUserIdOrderByCreatedAtAsc(userId)
                .stream()
                .filter(rating -> rating.getMovie().getSource() == MovieSource.POISK_KINO)
                .forEach(rating -> addGenres(counts, rating.getMovie().getGenres(), Math.max(1L, Math.round(rating.getRating()))));
        watchEventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(userId, VIEWED_EVENT)
                .stream()
                .filter(event -> event.getMovie().getSource() == MovieSource.POISK_KINO)
                .forEach(event -> addGenres(counts, event.getMovie().getGenres(), 1L));

        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        if (total == 0) {
            return List.of();
        }

        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(5)
                .map(entry -> new GenrePreferenceDto(entry.getKey(), entry.getValue(), entry.getValue() / (double) total))
                .toList();
    }

    private static void addGenres(Map<String, Long> counts, String genres, long weight) {
        if (genres == null || genres.isBlank()) {
            return;
        }
        for (String genre : genres.split("\\|")) {
            if (!genre.isBlank()) {
                counts.merge(genre, weight, Long::sum);
            }
        }
    }
}
