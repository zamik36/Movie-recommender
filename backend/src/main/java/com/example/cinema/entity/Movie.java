package com.example.cinema.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "movies")
public class Movie {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long externalMovieId;

    @Enumerated(EnumType.STRING)
    @Column
    private MovieSource source = MovieSource.MOVIELENS;

    private Long sourceMovieId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String genres;

    private String posterUrl;

    @Column(length = 2000)
    private String description;

    private Integer releaseYear;

    private Double externalRating;

    private String countries;

    private Integer movieLength;

    private Integer ageRating;

    private String type;

    private Long votes;

    private String alternativeTitle;

    private Instant lastSyncedAt;

    protected Movie() {
    }

    public Movie(Long externalMovieId, String title, String genres, String posterUrl, String description) {
        this.externalMovieId = externalMovieId;
        this.source = MovieSource.MOVIELENS;
        this.sourceMovieId = externalMovieId;
        this.title = title;
        this.genres = genres;
        this.posterUrl = posterUrl;
        this.description = description;
    }

    public Movie(
            Long externalMovieId,
            MovieSource source,
            Long sourceMovieId,
            String title,
            String genres,
            String posterUrl,
            String description,
            Integer releaseYear,
            Double externalRating,
            String countries,
            Integer movieLength,
            Integer ageRating,
            String type,
            Long votes,
            String alternativeTitle,
            Instant lastSyncedAt
    ) {
        this.externalMovieId = externalMovieId;
        this.source = source;
        this.sourceMovieId = sourceMovieId;
        this.title = title;
        this.genres = genres;
        this.posterUrl = posterUrl;
        this.description = description;
        this.releaseYear = releaseYear;
        this.externalRating = externalRating;
        this.countries = countries;
        this.movieLength = movieLength;
        this.ageRating = ageRating;
        this.type = type;
        this.votes = votes;
        this.alternativeTitle = alternativeTitle;
        this.lastSyncedAt = lastSyncedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getExternalMovieId() {
        return externalMovieId;
    }

    public MovieSource getSource() {
        return source == null ? MovieSource.MOVIELENS : source;
    }

    public Long getSourceMovieId() {
        return sourceMovieId == null ? externalMovieId : sourceMovieId;
    }

    public String getTitle() {
        return title;
    }

    public String getGenres() {
        return genres;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public String getDescription() {
        return description;
    }

    public Integer getReleaseYear() {
        return releaseYear;
    }

    public Double getExternalRating() {
        return externalRating;
    }

    public String getCountries() {
        return countries;
    }

    public Integer getMovieLength() {
        return movieLength;
    }

    public Integer getAgeRating() {
        return ageRating;
    }

    public String getType() {
        return type;
    }

    public Long getVotes() {
        return votes;
    }

    public String getAlternativeTitle() {
        return alternativeTitle;
    }

    public Instant getLastSyncedAt() {
        return lastSyncedAt;
    }

    public void syncExternalData(
            String title,
            String genres,
            String posterUrl,
            String description,
            Integer releaseYear,
            Double externalRating,
            String countries,
            Integer movieLength,
            Integer ageRating,
            String type,
            Long votes,
            String alternativeTitle,
            Instant lastSyncedAt
    ) {
        this.title = title;
        this.genres = genres;
        this.posterUrl = posterUrl;
        this.description = description;
        this.releaseYear = releaseYear;
        this.externalRating = externalRating;
        this.countries = countries;
        this.movieLength = movieLength;
        this.ageRating = ageRating;
        this.type = type;
        this.votes = votes;
        this.alternativeTitle = alternativeTitle;
        this.lastSyncedAt = lastSyncedAt;
    }
}
