package com.example.cinema.service;

import com.example.cinema.entity.ExternalQueryCache;
import com.example.cinema.repository.ExternalQueryCacheRepository;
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
public class ExternalQueryCacheService {
    private static final int SCHEMA_VERSION = 1;
    private static final Duration CACHE_TTL = Duration.ofDays(30);

    private final ExternalQueryCacheRepository repository;
    private final ObjectMapper objectMapper;

    public ExternalQueryCacheService(ExternalQueryCacheRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Optional<JsonNode> getFreshQuery(String provider, String cacheKey) {
        Instant now = Instant.now();
        return repository.findByProviderAndCacheKey(provider, cacheKey)
                .filter(cache -> cache.getExpiresAt().isAfter(now))
                .map(cache -> {
                    cache.markUsed(now);
                    return cache.getResponseJson();
                });
    }

    @Transactional
    public void saveQuery(String provider, String cacheKey, JsonNode responseJson) {
        if (cacheKey == null || cacheKey.isBlank() || responseJson == null || responseJson.isMissingNode() || responseJson.isNull()) {
            return;
        }
        Instant now = Instant.now();
        String hash = hash(responseJson);
        ExternalQueryCache cache = repository.findByProviderAndCacheKey(provider, cacheKey)
                .orElseGet(() -> new ExternalQueryCache(provider, cacheKey, responseJson, hash, now, now.plus(CACHE_TTL), SCHEMA_VERSION));
        cache.refresh(responseJson, hash, now, now.plus(CACHE_TTL), SCHEMA_VERSION);
        repository.save(cache);
    }

    public long count(String provider) {
        return repository.countByProvider(provider);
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
