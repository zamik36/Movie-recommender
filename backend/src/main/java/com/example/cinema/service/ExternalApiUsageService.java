package com.example.cinema.service;

import com.example.cinema.entity.ExternalApiRequestLog;
import com.example.cinema.repository.ExternalApiRequestLogRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExternalApiUsageService {
    private final ExternalApiRequestLogRepository repository;
    private final int dailyLimit;

    public ExternalApiUsageService(
            ExternalApiRequestLogRepository repository,
            @Value("${app.poiskkino.daily-request-limit:200}") int dailyLimit
    ) {
        this.repository = repository;
        this.dailyLimit = dailyLimit;
    }

    @Transactional
    public void recordBeforeCall(String provider, String endpoint, String requestKey) {
        long used = callsToday(provider);
        if (used >= dailyLimit) {
            throw new IllegalStateException("Дневной лимит PoiskKino API исчерпан: " + used + "/" + dailyLimit);
        }
        repository.save(new ExternalApiRequestLog(provider, endpoint, requestKey));
    }

    public long callsToday(String provider) {
        Instant startOfDay = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
        return repository.countByProviderAndRequestedAtAfter(provider, startOfDay);
    }

    public int dailyLimit() {
        return dailyLimit;
    }
}
