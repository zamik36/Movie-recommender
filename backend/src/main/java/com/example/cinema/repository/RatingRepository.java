package com.example.cinema.repository;

import com.example.cinema.entity.Rating;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingRepository extends JpaRepository<Rating, Long> {
    @EntityGraph(attributePaths = "movie")
    List<Rating> findByUserIdOrderByCreatedAtAsc(Long userId);

    boolean existsByUserIdAndMovieExternalMovieId(Long userId, Long externalMovieId);

    long countByUserId(Long userId);
}
