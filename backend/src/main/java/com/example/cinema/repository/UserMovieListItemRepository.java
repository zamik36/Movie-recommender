package com.example.cinema.repository;

import com.example.cinema.entity.UserMovieListItem;
import com.example.cinema.entity.UserMovieListType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserMovieListItemRepository extends JpaRepository<UserMovieListItem, Long> {
    @EntityGraph(attributePaths = "movie")
    List<UserMovieListItem> findByUserIdAndTypeOrderByCreatedAtDesc(Long userId, UserMovieListType type);

    Optional<UserMovieListItem> findByUserIdAndMovieIdAndType(Long userId, Long movieId, UserMovieListType type);

    boolean existsByUserIdAndMovieIdAndType(Long userId, Long movieId, UserMovieListType type);

    long countByUserIdAndType(Long userId, UserMovieListType type);
}
