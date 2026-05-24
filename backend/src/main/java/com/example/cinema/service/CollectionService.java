package com.example.cinema.service;

import com.example.cinema.dto.CollectionCategoryDto;
import com.example.cinema.dto.MovieDto;
import com.example.cinema.entity.MovieSource;
import com.example.cinema.repository.MovieRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CollectionService {
    private static final int COLLECTION_LIMIT = 20;
    private static final List<String> FEATURED_GENRES = List.of(
            "Action",
            "Drama",
            "Sci-Fi",
            "Comedy",
            "Thriller",
            "Adventure",
            "Romance"
    );

    private final MovieRepository movieRepository;

    public CollectionService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    public List<CollectionCategoryDto> categories() {
        return FEATURED_GENRES.stream()
                .map(this::categoryForGenre)
                .filter(category -> !category.movies().isEmpty())
                .toList();
    }

    private CollectionCategoryDto categoryForGenre(String genre) {
        List<MovieDto> movies = movieRepository.findBySourceAndGenresContainingIgnoreCase(MovieSource.POISK_KINO, genre).stream()
                .limit(COLLECTION_LIMIT)
                .map(MovieDto::from)
                .toList();
        return new CollectionCategoryDto(
                genre.toLowerCase().replaceAll("[^a-z0-9]+", "-"),
                titleForGenre(genre),
                subtitleForGenre(genre),
                genre,
                movies
        );
    }

    private static String titleForGenre(String genre) {
        return switch (genre) {
            case "Action" -> "Энергия и драйв";
            case "Drama" -> "Сильные истории";
            case "Sci-Fi" -> "Будущее рядом";
            case "Comedy" -> "Лёгкий вечер";
            case "Thriller" -> "Напряжённый выбор";
            case "Adventure" -> "Большое приключение";
            case "Romance" -> "Романтическое настроение";
            default -> genre;
        };
    }

    private static String subtitleForGenre(String genre) {
        return switch (genre) {
            case "Action" -> "Фильмы с темпом, погонями и высоким напряжением.";
            case "Drama" -> "Герои, решения и эмоции, которые остаются после титров.";
            case "Sci-Fi" -> "Научная фантастика, космос и технологичные миры.";
            case "Comedy" -> "Комедии для спокойного просмотра без тяжёлого настроения.";
            case "Thriller" -> "Саспенс, расследования и истории на грани.";
            case "Adventure" -> "Путешествия, открытия и большие экранные миры.";
            case "Romance" -> "Истории о близости, выборе и чувствах.";
            default -> "Подборка фильмов из каталога.";
        };
    }
}
