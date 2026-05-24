package com.example.cinema.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
        name = "external_movie_cache",
        uniqueConstraints = @UniqueConstraint(name = "uq_external_movie_cache_provider_movie", columnNames = {"provider", "provider_movie_id"})
)
public class ExternalMovieCache {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(name = "provider_movie_id", nullable = false)
    private Long providerMovieId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "response_json", nullable = false, columnDefinition = "jsonb")
    private JsonNode responseJson;

    @Column(name = "response_hash", nullable = false, length = 64)
    private String responseHash;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "last_used_at", nullable = false)
    private Instant lastUsedAt;

    @Column(name = "schema_version", nullable = false)
    private Integer schemaVersion;

    protected ExternalMovieCache() {
    }

    public ExternalMovieCache(
            String provider,
            Long providerMovieId,
            JsonNode responseJson,
            String responseHash,
            Instant fetchedAt,
            Instant expiresAt,
            Integer schemaVersion
    ) {
        this.provider = provider;
        this.providerMovieId = providerMovieId;
        this.responseJson = responseJson;
        this.responseHash = responseHash;
        this.fetchedAt = fetchedAt;
        this.expiresAt = expiresAt;
        this.lastUsedAt = fetchedAt;
        this.schemaVersion = schemaVersion;
    }

    public JsonNode getResponseJson() {
        return responseJson;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void refresh(JsonNode responseJson, String responseHash, Instant fetchedAt, Instant expiresAt, Integer schemaVersion) {
        this.responseJson = responseJson;
        this.responseHash = responseHash;
        this.fetchedAt = fetchedAt;
        this.expiresAt = expiresAt;
        this.lastUsedAt = fetchedAt;
        this.schemaVersion = schemaVersion;
    }

    public void markUsed(Instant usedAt) {
        this.lastUsedAt = usedAt;
    }
}
