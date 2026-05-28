package com.example.cinema.service;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import com.example.cinema.dto.RecommendationFeatureVector;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class OnnxRecommendationRankingModel implements RecommendationRankingModel {
    private static final Logger log = LoggerFactory.getLogger(OnnxRecommendationRankingModel.class);

    private final OrtEnvironment environment;
    private final OrtSession session;
    private final String inputName;
    private final String outputName;
    private final int featureCount;
    private final boolean available;

    public OnnxRecommendationRankingModel(ObjectMapper objectMapper) {
        OrtEnvironment env = null;
        OrtSession loadedSession = null;
        String loadedInputName = "features";
        String loadedOutputName = "score";
        int loadedFeatureCount = RecommendationFeatureExtractor.FEATURE_NAMES.size();
        boolean loaded = false;
        ClassPathResource modelResource = new ClassPathResource("ml/ranker.onnx");
        ClassPathResource metadataResource = new ClassPathResource("ml/ranker_metadata.json");
        if (modelResource.exists() && metadataResource.exists()) {
            try {
                JsonNode metadata = objectMapper.readTree(metadataResource.getInputStream());
                loadedInputName = metadata.path("input_name").asText(loadedInputName);
                loadedOutputName = metadata.path("output_name").asText(loadedOutputName);
                loadedFeatureCount = metadata.path("feature_names").size();
                validateFeatureContract(metadata.path("feature_names"));
                env = OrtEnvironment.getEnvironment();
                loadedSession = env.createSession(copyToTempFile(modelResource).toString(), new OrtSession.SessionOptions());
                loaded = true;
                log.info("Recommendation ranker loaded from classpath resource ml/ranker.onnx");
            } catch (Exception exception) {
                log.warn("Recommendation ranker is unavailable; candidate order fallback will be used", exception);
            }
        } else {
            log.info("Recommendation ranker resource ml/ranker.onnx was not found");
        }
        this.environment = env;
        this.session = loadedSession;
        this.inputName = loadedInputName;
        this.outputName = loadedOutputName;
        this.featureCount = loadedFeatureCount;
        this.available = loaded;
    }

    @Override
    public boolean available() {
        return available;
    }

    @Override
    public List<Double> score(List<RecommendationFeatureVector> features) {
        if (!available || features.isEmpty()) {
            return List.of();
        }
        float[][] input = new float[features.size()][featureCount];
        for (int i = 0; i < features.size(); i++) {
            float[] values = features.get(i).values();
            if (values.length != featureCount) {
                throw new IllegalArgumentException("Unexpected ranker feature count: " + values.length);
            }
            input[i] = values;
        }
        try (OnnxTensor tensor = OnnxTensor.createTensor(environment, input);
             OrtSession.Result result = session.run(Map.of(inputName, tensor))) {
            Object value = result.get(outputName).orElseThrow().getValue();
            return scoresFromOutput(value);
        } catch (OrtException exception) {
            throw new IllegalStateException("Recommendation ranker inference failed", exception);
        }
    }

    private static List<Double> scoresFromOutput(Object value) {
        List<Double> scores = new ArrayList<>();
        if (value instanceof float[][] matrix) {
            for (float[] row : matrix) {
                scores.add(row.length == 0 ? 0.0 : clamp(row[0]));
            }
            return scores;
        }
        if (value instanceof float[] vector) {
            for (float score : vector) {
                scores.add(clamp(score));
            }
            return scores;
        }
        throw new IllegalStateException("Unexpected ranker output shape");
    }

    private static void validateFeatureContract(JsonNode featureNames) {
        if (featureNames.size() != RecommendationFeatureExtractor.FEATURE_NAMES.size()) {
            throw new IllegalStateException("Ranker feature count does not match backend feature extractor");
        }
        for (int i = 0; i < featureNames.size(); i++) {
            String expected = RecommendationFeatureExtractor.FEATURE_NAMES.get(i);
            String actual = featureNames.get(i).asText();
            if (!expected.equals(actual)) {
                throw new IllegalStateException("Ranker feature mismatch at " + i + ": expected " + expected + ", got " + actual);
            }
        }
    }

    private static Path copyToTempFile(ClassPathResource resource) throws IOException {
        Path tempFile = Files.createTempFile("cinema-ranker-", ".onnx");
        tempFile.toFile().deleteOnExit();
        try (InputStream inputStream = resource.getInputStream()) {
            Files.copy(inputStream, tempFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        return tempFile;
    }

    private static double clamp(float value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    @PreDestroy
    public void close() throws OrtException {
        if (session != null) {
            session.close();
        }
    }
}
