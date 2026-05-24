package com.example.cinema.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(
        name = "user_movie_list_items",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "movie_id", "type"})
)
public class UserMovieListItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Movie movie;

    @Enumerated(EnumType.STRING)
    private UserMovieListType type;

    private Instant createdAt = Instant.now();

    protected UserMovieListItem() {
    }

    public UserMovieListItem(User user, Movie movie, UserMovieListType type) {
        this.user = user;
        this.movie = movie;
        this.type = type;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Movie getMovie() {
        return movie;
    }

    public UserMovieListType getType() {
        return type;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
