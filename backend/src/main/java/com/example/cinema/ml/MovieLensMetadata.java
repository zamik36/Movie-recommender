package com.example.cinema.ml;

import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class MovieLensMetadata {
    private final Map<Long, MovieLensMovie> movies = new HashMap<>();

    @PostConstruct
    void load() throws IOException {
        ClassPathResource resource = new ClassPathResource("ml/movies.csv");
        if (!resource.exists()) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                List<String> columns = parseCsvLine(line);
                if (columns.size() < 3) {
                    continue;
                }
                Long movieId = Long.valueOf(columns.get(0));
                List<String> genres = Arrays.stream(columns.get(2).split("\\|"))
                        .filter(value -> !value.isBlank())
                        .toList();
                movies.put(movieId, new MovieLensMovie(movieId, columns.get(1), genres));
            }
        }
    }

    public Optional<MovieLensMovie> find(Long movieId) {
        return Optional.ofNullable(movies.get(movieId));
    }

    public int size() {
        return movies.size();
    }

    private static List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char character = line.charAt(i);
            if (character == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (character == ',' && !quoted) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(character);
            }
        }
        values.add(current.toString());
        return values;
    }
}
