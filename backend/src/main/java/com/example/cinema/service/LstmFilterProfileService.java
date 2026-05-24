package com.example.cinema.service;

import com.example.cinema.dto.ModelPredictionRequestEvent;
import com.example.cinema.dto.TasteProfileDto;
import com.example.cinema.dto.WeightedPreferenceDto;
import com.example.cinema.entity.Movie;
import com.example.cinema.ml.MovieIdMapper;
import com.example.cinema.ml.MovieLensMetadata;
import com.example.cinema.ml.OnnxModelRunner;
import com.example.cinema.ml.ScoredPrediction;
import com.example.cinema.ml.SequenceBuilder;
import com.example.cinema.repository.RatingRepository;
import com.example.cinema.repository.WatchEventRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

@Service
public class LstmFilterProfileService {
    private static final String VIEWED_EVENT = "VIEWED";

    private final RatingRepository ratingRepository;
    private final WatchEventRepository watchEventRepository;
    private final OnnxModelRunner modelRunner;
    private final MovieIdMapper movieIdMapper;
    private final SequenceBuilder sequenceBuilder;
    private final MovieLensMetadata movieLensMetadata;
    private final ModelPredictionEventPublisher eventPublisher;
    private final ModelSettings settings;

    public LstmFilterProfileService(
            RatingRepository ratingRepository,
            WatchEventRepository watchEventRepository,
            OnnxModelRunner modelRunner,
            MovieIdMapper movieIdMapper,
            SequenceBuilder sequenceBuilder,
            MovieLensMetadata movieLensMetadata,
            ModelPredictionEventPublisher eventPublisher,
            ObjectMapper objectMapper
    ) {
        this.ratingRepository = ratingRepository;
        this.watchEventRepository = watchEventRepository;
        this.modelRunner = modelRunner;
        this.movieIdMapper = movieIdMapper;
        this.sequenceBuilder = sequenceBuilder;
        this.movieLensMetadata = movieLensMetadata;
        this.eventPublisher = eventPublisher;
        this.settings = ModelSettings.load(objectMapper);
    }

    public Optional<TasteProfileDto> profile(Long userId, TasteProfileDto fallbackProfile, int topK) {
        if (!modelRunner.isAvailable() || !movieIdMapper.hasMappings() || settings == null) {
            return Optional.empty();
        }

        List<Interaction> interactions = interactions(userId);
        List<Long> historyExternalMovieIds = interactions.stream()
                .map(interaction -> interaction.movie().getExternalMovieId())
                .toList();
        List<Integer> modelHistoryIds = historyExternalMovieIds.stream()
                .map(movieIdMapper::toModelIndex)
                .flatMap(Optional::stream)
                .toList();
        if (modelHistoryIds.isEmpty()) {
            return Optional.empty();
        }

        long[] inputIds = sequenceBuilder.buildPaddedSequence(modelHistoryIds, settings.sequenceLength());
        eventPublisher.publish(ModelPredictionRequestEvent.create(
                userId,
                topK,
                settings.sequenceLength(),
                historyExternalMovieIds,
                modelHistoryIds,
                inputIds,
                settings.inputName(),
                settings.outputName()
        ));

        List<ScoredPrediction> predictions;
        try {
            predictions = modelRunner.predictTopK(inputIds, Math.max(topK * 5, 20), settings.inputName(), settings.outputName());
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
        List<WeightedPreferenceDto> genres = predictedGenres(predictions);
        if (genres.isEmpty()) {
            return Optional.empty();
        }

        List<String> reasons = new ArrayList<>(fallbackProfile.reasons());
        reasons.add("жанровые фильтры усилены LSTM/ONNX по последовательности просмотров");
        return Optional.of(new TasteProfileDto(
                genres,
                fallbackProfile.countries(),
                fallbackProfile.yearFrom(),
                fallbackProfile.yearTo(),
                fallbackProfile.movieLengthFrom(),
                fallbackProfile.movieLengthTo(),
                fallbackProfile.minimumRating(),
                fallbackProfile.type(),
                reasons
        ));
    }

    public boolean available() {
        return modelRunner.isAvailable() && movieIdMapper.hasMappings() && settings != null && movieLensMetadata.size() > 0;
    }

    private List<Interaction> interactions(Long userId) {
        List<Interaction> values = new ArrayList<>();
        ratingRepository.findByUserIdOrderByCreatedAtAsc(userId)
                .forEach(rating -> values.add(new Interaction(rating.getMovie(), rating.getCreatedAt())));
        watchEventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(userId, VIEWED_EVENT)
                .forEach(event -> values.add(new Interaction(event.getMovie(), event.getCreatedAt())));
        return values.stream()
                .sorted(Comparator.comparing(Interaction::createdAt))
                .toList();
    }

    private List<WeightedPreferenceDto> predictedGenres(List<ScoredPrediction> predictions) {
        Map<String, Double> weights = new HashMap<>();
        int rank = 0;
        for (ScoredPrediction prediction : predictions) {
            rank++;
            Optional<Long> movieId = movieIdMapper.toExternalMovieId(prediction.modelIndex());
            if (movieId.isEmpty()) {
                continue;
            }
            double weight = Math.max(0.05, (predictions.size() - rank + 1) / (double) predictions.size());
            movieLensMetadata.find(movieId.get())
                    .ifPresent(movie -> movie.genres().forEach(genre -> weights.merge(genre, weight, Double::sum)));
        }

        double total = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total <= 0) {
            return List.of();
        }
        return weights.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder()))
                .limit(4)
                .map(entry -> new WeightedPreferenceDto(entry.getKey(), Math.round(entry.getValue() / total * 1000.0) / 1000.0))
                .toList();
    }

    private record Interaction(Movie movie, Instant createdAt) {
    }

    private record ModelSettings(int sequenceLength, String inputName, String outputName) {
        private static ModelSettings load(ObjectMapper objectMapper) {
            ClassPathResource resource = new ClassPathResource("ml/metadata.json");
            if (!resource.exists()) {
                return null;
            }
            try (InputStream inputStream = resource.getInputStream()) {
                JsonNode metadata = objectMapper.readTree(inputStream);
                return new ModelSettings(
                        metadata.path("sequence_length").asInt(20),
                        metadata.path("input_name").asText("input_ids"),
                        metadata.path("output_name").asText("logits")
                );
            } catch (IOException exception) {
                return null;
            }
        }
    }
}
