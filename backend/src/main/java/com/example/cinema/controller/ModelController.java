package com.example.cinema.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.cinema.ml.MovieIdMapper;
import com.example.cinema.ml.MovieLensMetadata;
import com.example.cinema.ml.OnnxModelRunner;
import com.example.cinema.service.ExternalApiUsageService;
import com.example.cinema.service.ExternalQueryCacheService;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/model")
public class ModelController {
    private static final String PROVIDER = "POISK_KINO";

    private final ObjectMapper objectMapper;
    private final OnnxModelRunner onnxModelRunner;
    private final MovieIdMapper movieIdMapper;
    private final MovieLensMetadata movieLensMetadata;
    private final ExternalApiUsageService apiUsageService;
    private final ExternalQueryCacheService queryCacheService;

    public ModelController(
            ObjectMapper objectMapper,
            OnnxModelRunner onnxModelRunner,
            MovieIdMapper movieIdMapper,
            MovieLensMetadata movieLensMetadata,
            ExternalApiUsageService apiUsageService,
            ExternalQueryCacheService queryCacheService
    ) {
        this.objectMapper = objectMapper;
        this.onnxModelRunner = onnxModelRunner;
        this.movieIdMapper = movieIdMapper;
        this.movieLensMetadata = movieLensMetadata;
        this.apiUsageService = apiUsageService;
        this.queryCacheService = queryCacheService;
    }

    @GetMapping("/metadata")
    public Map<String, Object> metadata() throws IOException {
        return Map.of(
                "metadata", readJson("ml/metadata.json"),
                "evaluation", readJson("ml/evaluation_report.json"),
                "onnxValidation", readJsonOrNull("ml/onnx_validation_report.json"),
                "runtime", Map.of(
                        "onnxAvailable", onnxModelRunner.isAvailable(),
                        "movieMappingsAvailable", movieIdMapper.hasMappings(),
                        "movieLensMetadataCount", movieLensMetadata.size()
                ),
                "poiskKino", Map.of(
                        "apiCallsToday", apiUsageService.callsToday(PROVIDER),
                        "dailyLimit", apiUsageService.dailyLimit(),
                        "queryCacheEntries", queryCacheService.count(PROVIDER)
                )
        );
    }

    private JsonNode readJson(String path) throws IOException {
        try (InputStream inputStream = new ClassPathResource(path).getInputStream()) {
            return objectMapper.readTree(inputStream);
        }
    }

    private JsonNode readJsonOrNull(String path) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            return objectMapper.nullNode();
        }
        try (InputStream inputStream = resource.getInputStream()) {
            return objectMapper.readTree(inputStream);
        }
    }
}
