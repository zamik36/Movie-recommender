package com.example.cinema.service;

import com.example.cinema.dto.ExternalMovieDto;
import com.example.cinema.dto.ExternalMovieSearchResponse;
import com.example.cinema.dto.MovieDto;
import com.example.cinema.dto.MovieMatchDto;
import com.example.cinema.dto.TasteProfileDto;
import com.example.cinema.entity.Movie;
import com.example.cinema.entity.MovieSource;
import com.example.cinema.repository.MovieRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class PoiskKinoMovieService {
    private static final String PROVIDER = "POISK_KINO";
    private static final int SEARCH_LIMIT = 10;
    private static final int CATALOG_LIMIT = 20;
    private static final int RECOMMENDATION_FETCH_LIMIT = 25;
    private static final long EXTERNAL_ID_OFFSET = 10_000_000_000L;
    private static final Map<String, String> GENRES = Map.ofEntries(
            Map.entry("боевик", "Action"),
            Map.entry("приключения", "Adventure"),
            Map.entry("мультфильм", "Animation"),
            Map.entry("аниме", "Animation"),
            Map.entry("семейный", "Children"),
            Map.entry("детский", "Children"),
            Map.entry("комедия", "Comedy"),
            Map.entry("криминал", "Crime"),
            Map.entry("документальный", "Documentary"),
            Map.entry("драма", "Drama"),
            Map.entry("биография", "Drama"),
            Map.entry("история", "Drama"),
            Map.entry("фэнтези", "Fantasy"),
            Map.entry("нуар", "Film-Noir"),
            Map.entry("ужасы", "Horror"),
            Map.entry("музыка", "Musical"),
            Map.entry("мюзикл", "Musical"),
            Map.entry("детектив", "Mystery"),
            Map.entry("мелодрама", "Romance"),
            Map.entry("романтика", "Romance"),
            Map.entry("фантастика", "Sci-Fi"),
            Map.entry("триллер", "Thriller"),
            Map.entry("военный", "War"),
            Map.entry("вестерн", "Western")
    );
    private static final Map<String, String> API_GENRES = reverseGenres();

    private final MovieRepository movieRepository;
    private final ExternalMovieMatchService matchService;
    private final ExternalMovieCacheService cacheService;
    private final ExternalQueryCacheService queryCacheService;
    private final ExternalApiUsageService apiUsageService;
    private final RestClient restClient;
    private final String apiKey;
    private final String baseUrl;

    public PoiskKinoMovieService(
            MovieRepository movieRepository,
            ExternalMovieMatchService matchService,
            ExternalMovieCacheService cacheService,
            ExternalQueryCacheService queryCacheService,
            ExternalApiUsageService apiUsageService,
            @Value("${app.poiskkino.api-key:${app.tmdb.api-key:}}") String apiKey,
            @Value("${app.poiskkino.base-url:https://api.poiskkino.dev}") String baseUrl
    ) {
        this.movieRepository = movieRepository;
        this.matchService = matchService;
        this.cacheService = cacheService;
        this.queryCacheService = queryCacheService;
        this.apiUsageService = apiUsageService;
        this.restClient = RestClient.create();
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
    }

    public ExternalMovieSearchResponse search(String query, int page, Long userId) {
        try {
            String uri = UriComponentsBuilder.fromHttpUrl(baseUrl)
                    .path("/v1.4/movie/search")
                    .queryParam("query", query)
                    .queryParam("page", Math.max(1, page))
                    .queryParam("limit", SEARCH_LIMIT)
                    .build()
                    .toUriString();

            String cacheKey = cacheKey("search", uri);
            JsonNode response = queryCacheService.getFreshQuery(PROVIDER, cacheKey)
                    .orElseGet(() -> {
                        ensureConfigured();
                        JsonNode fresh = get(uri, "movie.search");
                        queryCacheService.saveQuery(PROVIDER, cacheKey, fresh);
                        return fresh;
                    });
            List<ExternalMovieDto> results = externalMoviesFromDocs(response.path("docs"), userId, true).stream()
                    .map(this::saveSearchResult)
                    .toList();
            return new ExternalMovieSearchResponse(
                    response.path("page").asInt(Math.max(1, page)),
                    response.path("pages").asInt(1),
                    results
            );
        } catch (RuntimeException exception) {
            List<ExternalMovieDto> cached = movieRepository.findBySourceAndTitleContainingIgnoreCase(MovieSource.POISK_KINO, query).stream()
                    .limit(SEARCH_LIMIT)
                    .map(this::fromCachedMovie)
                    .map(movie -> withMatch(movie, matchService.match(userId, movie)))
                    .toList();
            if (!cached.isEmpty()) {
                return new ExternalMovieSearchResponse(1, 1, cached);
            }
            throw exception;
        }
    }

    public ExternalMovieDto details(Long movieId, Long userId) {
        ExternalMovieDto movie = loadDetails(movieId);
        return withMatch(movie, matchService.match(userId, movie));
    }

    @Transactional
    public MovieDto importMovie(Long movieId, Long userId) {
        ExternalMovieDto external = details(movieId, userId);
        Movie movie = upsertMovie(external);
        return MovieDto.from(movie, external.matchScore(), external.matchReasons());
    }

    public MovieMatchDto match(Long movieId, Long userId) {
        return matchService.match(userId, loadDetails(movieId));
    }

    @Transactional
    public List<MovieDto> catalog(String query, String genre, String country, Integer yearFrom, Integer yearTo, Integer minLength, Integer maxLength, Double minRating, Long userId) {
        if (query != null && !query.isBlank()) {
            List<MovieDto> cached = movieRepository.findBySourceAndTitleContainingIgnoreCase(MovieSource.POISK_KINO, query).stream()
                    .limit(SEARCH_LIMIT)
                    .map(MovieDto::from)
                    .toList();
            if (cached.size() >= SEARCH_LIMIT) {
                return cached;
            }
            return search(query, 1, userId).results().stream()
                    .map(this::upsertMovie)
                    .map(MovieDto::from)
                    .toList();
        }
        List<MovieDto> apiResults = fetchByFilters(genre, country, yearFrom, yearTo, minLength, maxLength, minRating, "movie", userId, Set.of(), CATALOG_LIMIT).stream()
                .map(MovieDto::from)
                .toList();
        if (!apiResults.isEmpty()) {
            return apiResults;
        }
        return cachedCatalog(genre, country, minRating, "movie", CATALOG_LIMIT);
    }

    @Transactional
    public CandidateResult recommendedCandidates(TasteProfileDto profile, int topK, Long userId, Set<Long> excludedMovieIds) {
        int limit = Math.max(1, topK);
        String genre = profile.genres().isEmpty() ? null : profile.genres().get(0).value();
        String country = profile.countries().isEmpty() ? null : profile.countries().get(0).value();
        Map<Long, Movie> merged = new LinkedHashMap<>();

        List<Movie> primary = fetchByFilters(
                genre,
                country,
                profile.yearFrom(),
                profile.yearTo(),
                profile.movieLengthFrom(),
                profile.movieLengthTo(),
                profile.minimumRating(),
                profile.type(),
                userId,
                excludedMovieIds,
                limit
        );
        addCandidates(merged, primary, limit);

        if (merged.size() < limit && hasRestrictiveFilters(genre, country, profile)) {
            Set<Long> excluded = expandedExclusions(excludedMovieIds, merged);
            List<Movie> relaxed = fetchByFilters(
                    genre,
                    null,
                    null,
                    null,
                    null,
                    null,
                    profile.minimumRating(),
                    profile.type(),
                    userId,
                    excluded,
                    limit - merged.size()
            );
            addCandidates(merged, relaxed, limit);
        }

        if (merged.size() < limit) {
            Set<Long> excluded = expandedExclusions(excludedMovieIds, merged);
            List<Movie> broad = fetchByFilters(
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    relaxedMinimumRating(profile.minimumRating()),
                    profile.type(),
                    userId,
                    excluded,
                    limit - merged.size()
            );
            addCandidates(merged, broad, limit);
        }

        if (merged.size() < limit) {
            Set<Long> excluded = expandedExclusions(excludedMovieIds, merged);
            List<Movie> popular = movieRepository.findPopularMovies(MovieSource.POISK_KINO).stream()
                    .filter(movie -> !excluded.contains(movie.getId()))
                    .limit(limit - merged.size())
                    .toList();
            addCandidates(merged, popular, limit);
        }

        return new CandidateResult(merged.values().stream()
                .limit(limit)
                .map(MovieDto::from)
                .toList(), primary.isEmpty());
    }

    private static void addCandidates(Map<Long, Movie> target, List<Movie> movies, int limit) {
        for (Movie movie : movies) {
            if (target.size() >= limit) {
                return;
            }
            target.putIfAbsent(movie.getId(), movie);
        }
    }

    private static Set<Long> expandedExclusions(Set<Long> excludedMovieIds, Map<Long, Movie> selectedMovies) {
        Set<Long> values = new java.util.HashSet<>(excludedMovieIds);
        values.addAll(selectedMovies.keySet());
        return values;
    }

    private static boolean hasRestrictiveFilters(String genre, String country, TasteProfileDto profile) {
        return (genre != null && !genre.isBlank())
                || (country != null && !country.isBlank())
                || profile.yearFrom() != null
                || profile.yearTo() != null
                || profile.movieLengthFrom() != null
                || profile.movieLengthTo() != null;
    }

    private static Double relaxedMinimumRating(Double minimumRating) {
        if (minimumRating == null) {
            return 7.0;
        }
        return Math.min(minimumRating, 7.0);
    }

    private List<Movie> fetchByFilters(
            String genre,
            String country,
            Integer yearFrom,
            Integer yearTo,
            Integer minLength,
            Integer maxLength,
            Double minRating,
            String type,
            Long userId,
            Set<Long> excludedMovieIds,
            int limit
    ) {
        List<Movie> cachedMovies = cachedCatalog(genre, country, minRating, type, limit).stream()
                .map(dto -> movieRepository.findById(dto.movieId()))
                .flatMap(Optional::stream)
                .filter(movie -> yearFrom == null || (movie.getReleaseYear() != null && movie.getReleaseYear() >= yearFrom))
                .filter(movie -> yearTo == null || (movie.getReleaseYear() != null && movie.getReleaseYear() <= yearTo))
                .filter(movie -> minLength == null || (movie.getMovieLength() != null && movie.getMovieLength() >= minLength))
                .filter(movie -> maxLength == null || (movie.getMovieLength() != null && movie.getMovieLength() <= maxLength))
                .filter(movie -> !excludedMovieIds.contains(movie.getId()))
                .limit(limit)
                .toList();
        if (cachedMovies.size() >= limit) {
            return cachedMovies;
        }

        try {
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(baseUrl)
                    .path("/v1.4/movie")
                    .queryParam("page", 1)
                    .queryParam("limit", Math.min(RECOMMENDATION_FETCH_LIMIT, Math.max(1, limit)))
                    .queryParam("notNullFields", "poster.url")
                    .queryParam("type", normalizedType(type))
                    .queryParam("sortField", "votes.kp")
                    .queryParam("sortType", "-1");
            if (genre != null && !genre.isBlank()) {
                builder.queryParam("genres.name", toApiGenre(genre));
            }
            if (country != null && !country.isBlank()) {
                builder.queryParam("countries.name", country);
            }
            if (yearFrom != null || yearTo != null) {
                builder.queryParam("year", range(yearFrom, yearTo));
            }
            if (minLength != null || maxLength != null) {
                builder.queryParam("movieLength", range(minLength, maxLength));
            }
            if (minRating != null) {
                builder.queryParam("rating.kp", String.format(Locale.ROOT, "%.1f-10", minRating));
            }

            String uri = builder.build().toUriString();
            String cacheKey = cacheKey("filters", uri);
            JsonNode response = queryCacheService.getFreshQuery(PROVIDER, cacheKey)
                    .orElseGet(() -> {
                        ensureConfigured();
                        JsonNode fresh = get(uri, "movie.filters");
                        queryCacheService.saveQuery(PROVIDER, cacheKey, fresh);
                        return fresh;
                    });
            List<Movie> apiMovies = externalMoviesFromDocs(response.path("docs"), userId, true).stream()
                    .map(this::upsertMovie)
                    .filter(movie -> !excludedMovieIds.contains(movie.getId()))
                    .toList();
            Map<Long, Movie> merged = new LinkedHashMap<>();
            cachedMovies.forEach(movie -> merged.put(movie.getId(), movie));
            apiMovies.forEach(movie -> merged.put(movie.getId(), movie));
            return merged.values().stream().limit(limit).toList();
        } catch (RuntimeException exception) {
            return cachedMovies;
        }
    }

    private List<MovieDto> cachedCatalog(String genre, String country, Double minRating, String type, int limit) {
        return movieRepository.findBySourceOrderByLastSyncedAtDesc(MovieSource.POISK_KINO).stream()
                .filter(movie -> genre == null || genre.isBlank() || containsValue(movie.getGenres(), genre))
                .filter(movie -> country == null || country.isBlank() || containsValue(movie.getCountries(), country))
                .filter(movie -> minRating == null || (movie.getExternalRating() != null && movie.getExternalRating() >= minRating))
                .filter(movie -> type == null || type.isBlank() || type.equalsIgnoreCase(movie.getType()))
                .sorted(Comparator.comparing((Movie movie) -> movie.getVotes() == null ? 0L : movie.getVotes()).reversed())
                .limit(limit)
                .map(MovieDto::from)
                .toList();
    }

    private ExternalMovieDto loadDetails(Long movieId) {
        Optional<JsonNode> cached = cacheService.getFreshMovie(PROVIDER, movieId);
        if (cached.isPresent()) {
            return fromMovieNode(cached.get());
        }
        try {
            ensureConfigured();
            String uri = UriComponentsBuilder.fromHttpUrl(baseUrl)
                    .path("/v1.4/movie/{movieId}")
                    .build(movieId)
                    .toString();
            JsonNode response = get(uri, "movie.details");
            cacheService.saveMovie(PROVIDER, movieId, response);
            return fromMovieNode(response);
        } catch (RuntimeException exception) {
            return cacheService.getAnyMovie(PROVIDER, movieId)
                    .map(this::fromMovieNode)
                    .or(() -> movieRepository.findBySourceAndSourceMovieId(MovieSource.POISK_KINO, movieId).map(this::fromCachedMovie))
                    .orElseThrow(() -> exception);
        }
    }

    private JsonNode get(String uri, String endpoint) {
        try {
            apiUsageService.recordBeforeCall(PROVIDER, endpoint, uri);
            return restClient.get()
                    .uri(uri)
                    .header("X-API-KEY", apiKey)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException exception) {
            throw new IllegalStateException(readProviderError(exception), exception);
        }
    }

    private void ensureConfigured() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("PoiskKino API key не настроен. Укажите переменную POISKKINO_API_KEY.");
        }
    }

    private List<ExternalMovieDto> externalMoviesFromDocs(JsonNode docs, Long userId, boolean saveCache) {
        List<ExternalMovieDto> results = new ArrayList<>();
        for (JsonNode item : docs) {
            if (!isMovie(item)) {
                continue;
            }
            Long providerMovieId = item.path("id").asLong();
            if (saveCache) {
                cacheService.saveMovie(PROVIDER, providerMovieId, item);
            }
            ExternalMovieDto movie = fromMovieNode(item);
            MovieMatchDto match = matchService.match(userId, movie);
            results.add(withMatch(movie, match));
        }
        return results;
    }

    private Movie upsertMovie(ExternalMovieDto external) {
        Movie movie = movieRepository.findBySourceAndSourceMovieId(MovieSource.POISK_KINO, external.externalMovieId())
                .orElseGet(() -> new Movie(
                        providerExternalId(external.externalMovieId()),
                        MovieSource.POISK_KINO,
                        external.externalMovieId(),
                        external.title(),
                        String.join("|", external.genres()),
                        external.posterUrl(),
                        external.description(),
                        external.releaseYear(),
                        external.externalRating(),
                        String.join("|", external.countries()),
                        external.movieLength(),
                        external.ageRating(),
                        external.type(),
                        popularityAsVotes(external.popularity()),
                        null,
                        Instant.now()
                ));
        movie.syncExternalData(
                external.title(),
                String.join("|", external.genres()),
                external.posterUrl(),
                external.description(),
                external.releaseYear(),
                external.externalRating(),
                String.join("|", external.countries()),
                external.movieLength(),
                external.ageRating(),
                external.type(),
                popularityAsVotes(external.popularity()),
                null,
                Instant.now()
        );
        return movieRepository.save(movie);
    }

    private ExternalMovieDto fromMovieNode(JsonNode item) {
        Long providerMovieId = item.path("id").asLong();
        return new ExternalMovieDto(
                providerMovieId,
                importedMovieId(providerMovieId),
                title(item),
                genres(item.path("genres")),
                posterUrl(item.path("poster")),
                description(item),
                releaseYear(item.path("year")),
                rating(item.path("rating")),
                countries(item.path("countries")),
                positiveInteger(item.path("movieLength")),
                positiveInteger(item.path("ageRating")),
                item.path("type").asText("movie"),
                item.path("votes").path("kp").asDouble(0.0),
                null,
                List.of()
        );
    }

    private ExternalMovieDto fromCachedMovie(Movie movie) {
        return new ExternalMovieDto(
                movie.getSourceMovieId(),
                movie.getId(),
                movie.getTitle(),
                splitValues(movie.getGenres()),
                movie.getPosterUrl(),
                movie.getDescription(),
                movie.getReleaseYear(),
                movie.getExternalRating(),
                splitValues(movie.getCountries()),
                movie.getMovieLength(),
                movie.getAgeRating(),
                movie.getType(),
                movie.getVotes() == null ? 0.0 : movie.getVotes().doubleValue(),
                null,
                List.of()
        );
    }

    private ExternalMovieDto saveSearchResult(ExternalMovieDto movie) {
        Movie saved = upsertMovie(movie);
        return new ExternalMovieDto(
                movie.externalMovieId(),
                saved.getId(),
                movie.title(),
                movie.genres(),
                movie.posterUrl(),
                movie.description(),
                movie.releaseYear(),
                movie.externalRating(),
                movie.countries(),
                movie.movieLength(),
                movie.ageRating(),
                movie.type(),
                movie.popularity(),
                movie.matchScore(),
                movie.matchReasons()
        );
    }

    private Long importedMovieId(Long providerMovieId) {
        return movieRepository.findBySourceAndSourceMovieId(MovieSource.POISK_KINO, providerMovieId)
                .map(Movie::getId)
                .orElse(null);
    }

    private static ExternalMovieDto withMatch(ExternalMovieDto movie, MovieMatchDto match) {
        return new ExternalMovieDto(
                movie.externalMovieId(),
                movie.importedMovieId(),
                movie.title(),
                movie.genres(),
                movie.posterUrl(),
                movie.description(),
                movie.releaseYear(),
                movie.externalRating(),
                movie.countries(),
                movie.movieLength(),
                movie.ageRating(),
                movie.type(),
                movie.popularity(),
                match.matchScore(),
                match.matchReasons()
        );
    }

    private static boolean isMovie(JsonNode item) {
        String type = item.path("type").asText("movie");
        return type.equals("movie") || type.equals("cartoon") || type.equals("anime");
    }

    private static String title(JsonNode item) {
        String name = item.path("name").asText("");
        if (!name.isBlank()) {
            return name;
        }
        String alternativeName = item.path("alternativeName").asText("");
        if (!alternativeName.isBlank()) {
            return alternativeName;
        }
        String enName = item.path("enName").asText("");
        return enName.isBlank() ? "Без названия" : enName;
    }

    private static String description(JsonNode item) {
        String description = item.path("description").asText("");
        if (!description.isBlank()) {
            return description;
        }
        return item.path("shortDescription").asText("");
    }

    private static List<String> genres(JsonNode genreObjects) {
        List<String> genres = new ArrayList<>();
        for (JsonNode genreObject : genreObjects) {
            String normalized = normalizeGenre(genreObject.path("name").asText());
            if (!normalized.isBlank() && !genres.contains(normalized)) {
                genres.add(normalized);
            }
        }
        return genres;
    }

    private static List<String> countries(JsonNode countryObjects) {
        List<String> countries = new ArrayList<>();
        for (JsonNode countryObject : countryObjects) {
            String country = countryObject.path("name").asText("");
            if (!country.isBlank() && !countries.contains(country)) {
                countries.add(country);
            }
        }
        return countries;
    }

    private static String normalizeGenre(String genre) {
        String key = genre.toLowerCase(Locale.ROOT).trim();
        return GENRES.getOrDefault(key, genre);
    }

    private static String posterUrl(JsonNode poster) {
        String url = poster.path("url").asText("");
        if (!url.isBlank()) {
            return url;
        }
        return poster.path("previewUrl").asText("");
    }

    private static Integer releaseYear(JsonNode year) {
        return positiveInteger(year);
    }

    private static Integer positiveInteger(JsonNode node) {
        return node.isNumber() && node.asInt() > 0 ? node.asInt() : null;
    }

    private static Double rating(JsonNode rating) {
        double kp = rating.path("kp").asDouble(0.0);
        if (kp > 0) {
            return kp;
        }
        double imdb = rating.path("imdb").asDouble(0.0);
        return imdb > 0 ? imdb : null;
    }

    private static String readProviderError(RestClientResponseException exception) {
        String body = exception.getResponseBodyAsString();
        if (body == null || body.isBlank()) {
            return "PoiskKino вернул ошибку: " + exception.getStatusCode();
        }
        return "PoiskKino вернул ошибку: " + body;
    }

    private static Long providerExternalId(Long providerMovieId) {
        return -EXTERNAL_ID_OFFSET - Math.abs(providerMovieId);
    }

    private static Long popularityAsVotes(Double popularity) {
        return popularity == null ? null : Math.round(popularity);
    }

    private static String range(Integer from, Integer to) {
        if (from != null && to != null) {
            return from + "-" + to;
        }
        if (from != null) {
            return from + "-";
        }
        return "-" + to;
    }

    private static String toApiGenre(String genre) {
        return API_GENRES.getOrDefault(genre, genre);
    }

    private static String normalizedType(String type) {
        return type == null || type.isBlank() ? "movie" : type;
    }

    private static String cacheKey(String namespace, String uri) {
        return namespace + ":" + Integer.toHexString(uri.hashCode());
    }

    private static boolean containsValue(String pipeSeparated, String value) {
        if (pipeSeparated == null || pipeSeparated.isBlank()) {
            return false;
        }
        return splitValues(pipeSeparated).stream().anyMatch(item -> item.equalsIgnoreCase(value));
    }

    private static List<String> splitValues(String pipeSeparated) {
        if (pipeSeparated == null || pipeSeparated.isBlank()) {
            return List.of();
        }
        return List.of(pipeSeparated.split("\\|")).stream()
                .filter(value -> !value.isBlank())
                .toList();
    }

    private static Map<String, String> reverseGenres() {
        Map<String, String> values = new LinkedHashMap<>();
        GENRES.forEach((apiGenre, normalized) -> values.putIfAbsent(normalized, apiGenre));
        return values;
    }

    public record CandidateResult(List<MovieDto> movies, boolean fallbackOnly) {
    }
}
