package com.example.cinema.ml;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class MovieIdMapper {
    private final Map<String, Integer> encoder;
    private final Map<String, Long> decoder;

    public MovieIdMapper(ObjectMapper objectMapper) {
        this.encoder = load(objectMapper, "ml/movie_encoder.json", new TypeReference<>() {});
        this.decoder = load(objectMapper, "ml/movie_decoder.json", new TypeReference<>() {});
    }

    private static <T> Map<String, T> load(ObjectMapper objectMapper, String path, TypeReference<Map<String, T>> type) {
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            return Collections.emptyMap();
        }
        try (InputStream inputStream = resource.getInputStream()) {
            return objectMapper.readValue(inputStream, type);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot load mapping " + path, exception);
        }
    }

    public Optional<Integer> toModelIndex(Long externalMovieId) {
        return Optional.ofNullable(encoder.get(String.valueOf(externalMovieId)));
    }

    public Optional<Long> toExternalMovieId(int modelIndex) {
        return Optional.ofNullable(decoder.get(String.valueOf(modelIndex)));
    }

    public boolean hasMappings() {
        return !encoder.isEmpty() && !decoder.isEmpty();
    }
}
