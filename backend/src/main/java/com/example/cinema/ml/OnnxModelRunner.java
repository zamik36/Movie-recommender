package com.example.cinema.ml;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class OnnxModelRunner {
    private static final Logger log = LoggerFactory.getLogger(OnnxModelRunner.class);

    private final OrtEnvironment environment;
    private final OrtSession session;
    private final boolean available;

    public OnnxModelRunner() {
        OrtEnvironment env = null;
        OrtSession loadedSession = null;
        boolean loaded = false;
        ClassPathResource modelResource = new ClassPathResource("ml/model.onnx");
        if (modelResource.exists()) {
            try {
                env = OrtEnvironment.getEnvironment();
                Path modelFile = copyToTempFile(modelResource);
                loadedSession = env.createSession(modelFile.toString(), new OrtSession.SessionOptions());
                loaded = true;
                log.info("ONNX model loaded from classpath resource ml/model.onnx");
            } catch (Exception exception) {
                log.warn("ONNX model is unavailable; recommendation service will use fallback strategy", exception);
            }
        } else {
            log.info("ONNX model resource ml/model.onnx was not found; fallback recommendations are enabled");
        }
        this.environment = env;
        this.session = loadedSession;
        this.available = loaded;
    }

    private static Path copyToTempFile(ClassPathResource resource) throws IOException {
        Path tempFile = Files.createTempFile("cinema-model-", ".onnx");
        tempFile.toFile().deleteOnExit();
        try (InputStream inputStream = resource.getInputStream()) {
            Files.copy(inputStream, tempFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        return tempFile;
    }

    public boolean isAvailable() {
        return available;
    }

    public List<ScoredPrediction> predictTopK(long[] inputMovieIds, int topK, String inputName, String outputName) {
        if (!available) {
            return List.of();
        }
        long[][] input = new long[][]{inputMovieIds};
        try (OnnxTensor tensor = OnnxTensor.createTensor(environment, input);
             OrtSession.Result result = session.run(Map.of(inputName, tensor))) {
            Object value = result.get(outputName).orElseThrow().getValue();
            if (!(value instanceof float[][] logits) || logits.length == 0) {
                throw new IllegalStateException("Unexpected ONNX output shape");
            }
            return topK(logits[0], topK);
        } catch (OrtException exception) {
            throw new IllegalStateException("ONNX inference failed", exception);
        }
    }

    private static List<ScoredPrediction> topK(float[] logits, int topK) {
        List<ScoredPrediction> scored = new ArrayList<>();
        for (int i = 1; i < logits.length; i++) {
            scored.add(new ScoredPrediction(i, logits[i]));
        }
        return scored.stream()
                .sorted(Comparator.comparingDouble(ScoredPrediction::score).reversed())
                .limit(topK)
                .toList();
    }

    @PreDestroy
    public void close() throws OrtException {
        if (session != null) {
            session.close();
        }
    }
}
