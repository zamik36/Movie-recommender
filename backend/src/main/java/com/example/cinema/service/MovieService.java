package com.example.cinema.service;

import com.example.cinema.dto.MovieDto;
import com.example.cinema.entity.Movie;
import com.example.cinema.entity.MovieSource;
import com.example.cinema.repository.MovieRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class MovieService {
    private final MovieRepository movieRepository;
    private final PoiskKinoMovieService poiskKinoMovieService;

    public MovieService(MovieRepository movieRepository, PoiskKinoMovieService poiskKinoMovieService) {
        this.movieRepository = movieRepository;
        this.poiskKinoMovieService = poiskKinoMovieService;
    }

    public List<MovieDto> findAll() {
        List<MovieDto> cached = movieRepository.findBySourceOrderByLastSyncedAtDesc(MovieSource.POISK_KINO).stream()
                .map(MovieDto::from)
                .toList();
        if (!cached.isEmpty()) {
            return cached;
        }
        return poiskKinoMovieService.catalog(null, null, null, 2010, null, 80, 180, 7.0, null);
    }

    public List<MovieDto> catalog(String query, String genre, String country, Integer yearFrom, Integer yearTo, Integer minLength, Integer maxLength, Double minRating, Long userId) {
        return poiskKinoMovieService.catalog(query, genre, country, yearFrom, yearTo, minLength, maxLength, minRating, userId);
    }

    public MovieDto findById(Long movieId) {
        return MovieDto.from(getById(movieId));
    }

    public Movie getById(Long movieId) {
        return movieRepository.findById(movieId)
                .orElseThrow(() -> new IllegalArgumentException("Фильм не найден: " + movieId));
    }

    public Movie getByExternalMovieId(Long movieLensMovieId) {
        return movieRepository.findByExternalMovieId(movieLensMovieId)
                .orElseThrow(() -> new IllegalArgumentException("Фильм не найден: " + movieLensMovieId));
    }

    public MovieDto findByExternalMovieId(Long movieLensMovieId) {
        return MovieDto.from(getByExternalMovieId(movieLensMovieId));
    }

    public List<MovieDto> search(String query) {
        return movieRepository.findBySourceAndTitleContainingIgnoreCase(MovieSource.POISK_KINO, query).stream().map(MovieDto::from).toList();
    }

    public List<MovieDto> byGenre(String genre) {
        return movieRepository.findBySourceAndGenresContainingIgnoreCase(MovieSource.POISK_KINO, genre).stream().map(MovieDto::from).toList();
    }
}
