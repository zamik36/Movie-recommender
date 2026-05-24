package com.example.cinema.repository;

import com.example.cinema.entity.ExternalApiRequestLog;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExternalApiRequestLogRepository extends JpaRepository<ExternalApiRequestLog, Long> {
    long countByProviderAndRequestedAtAfter(String provider, Instant requestedAt);
}
