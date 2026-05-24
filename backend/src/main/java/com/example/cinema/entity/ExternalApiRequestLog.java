package com.example.cinema.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "external_api_request_logs")
public class ExternalApiRequestLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(nullable = false, length = 80)
    private String endpoint;

    @Column(name = "request_key", nullable = false, length = 1000)
    private String requestKey;

    @Column(nullable = false)
    private Instant requestedAt = Instant.now();

    protected ExternalApiRequestLog() {
    }

    public ExternalApiRequestLog(String provider, String endpoint, String requestKey) {
        this.provider = provider;
        this.endpoint = endpoint;
        this.requestKey = requestKey;
    }
}
