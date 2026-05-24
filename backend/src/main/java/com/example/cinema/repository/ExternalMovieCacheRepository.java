package com.example.cinema.repository;

import com.example.cinema.entity.ExternalMovieCache;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExternalMovieCacheRepository extends JpaRepository<ExternalMovieCache, Long> {
    Optional<ExternalMovieCache> findByProviderAndProviderMovieId(String provider, Long providerMovieId);
}
