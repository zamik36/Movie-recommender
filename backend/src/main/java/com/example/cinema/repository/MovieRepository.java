package com.example.cinema.repository;

import com.example.cinema.entity.Movie;
import com.example.cinema.entity.MovieSource;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

public interface MovieRepository extends JpaRepository<Movie, Long> {
    Optional<Movie> findByExternalMovieId(Long externalMovieId);

    Optional<Movie> findBySourceAndSourceMovieId(MovieSource source, Long sourceMovieId);

    List<Movie> findBySourceOrderByLastSyncedAtDesc(MovieSource source);

    List<Movie> findByTitleContainingIgnoreCase(String title);

    List<Movie> findBySourceAndTitleContainingIgnoreCase(MovieSource source, String title);

    List<Movie> findByGenresContainingIgnoreCase(String genre);

    List<Movie> findBySourceAndGenresContainingIgnoreCase(MovieSource source, String genre);

    @Query("""
            select m from Movie m
            left join Rating r on r.movie = m
            where m.source = :source
            group by m
            order by coalesce(avg(r.rating), m.externalRating, 0) desc, count(r.id) desc, m.votes desc, m.title asc
            """)
    List<Movie> findPopularMovies(@Param("source") MovieSource source);
}
