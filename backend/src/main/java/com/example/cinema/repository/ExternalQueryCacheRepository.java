package com.example.cinema.repository;

import com.example.cinema.entity.ExternalQueryCache;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExternalQueryCacheRepository extends JpaRepository<ExternalQueryCache, Long> {
    Optional<ExternalQueryCache> findByProviderAndCacheKey(String provider, String cacheKey);

    long countByProvider(String provider);
}
