package com.example.cinema.service;

import com.example.cinema.entity.ExternalMovieCache;
import com.example.cinema.repository.ExternalMovieCacheRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExternalMovieCacheService {
    private static final int SCHEMA_VERSION = 1;
    private static final Duration CACHE_TTL = Duration.ofDays(180);

    private final ExternalMovieCacheRepository repository;
    private final ObjectMapper objectMapper;

    public ExternalMovieCacheService(ExternalMovieCacheRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void saveMovie(String provider, Long providerMovieId, JsonNode responseJson) {
        if (providerMovieId == null || providerMovieId <= 0 || responseJson == null || responseJson.isMissingNode() || responseJson.isNull()) {
            return;
        }
        Instant now = Instant.now();
        String hash = hash(responseJson);
        ExternalMovieCache cache = repository.findByProviderAndProviderMovieId(provider, providerMovieId)
                .orElseGet(() -> new ExternalMovieCache(provider, providerMovieId, responseJson, hash, now, now.plus(CACHE_TTL), SCHEMA_VERSION));
        cache.refresh(responseJson, hash, now, now.plus(CACHE_TTL), SCHEMA_VERSION);
        repository.save(cache);
    }

    @Transactional
    public Optional<JsonNode> getFreshMovie(String provider, Long providerMovieId) {
        Instant now = Instant.now();
        return repository.findByProviderAndProviderMovieId(provider, providerMovieId)
                .filter(cache -> cache.getExpiresAt().isAfter(now))
                .map(cache -> {
                    cache.markUsed(now);
                    return cache.getResponseJson();
                });
    }

    @Transactional
    public Optional<JsonNode> getAnyMovie(String provider, Long providerMovieId) {
        Instant now = Instant.now();
        return repository.findByProviderAndProviderMovieId(provider, providerMovieId)
                .map(cache -> {
                    cache.markUsed(now);
                    return cache.getResponseJson();
                });
    }

    private String hash(JsonNode jsonNode) {
        try {
            byte[] json = objectMapper.writeValueAsBytes(jsonNode);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(json));
        } catch (JsonProcessingException | NoSuchAlgorithmException exception) {
            return Integer.toHexString(jsonNode.toString().hashCode());
        }
    }
}
