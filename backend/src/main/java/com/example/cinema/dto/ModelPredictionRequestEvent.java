package com.example.cinema.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ModelPredictionRequestEvent(
        UUID eventId,
        Instant requestedAt,
        Long userId,
        int topK,
        int sequenceLength,
        List<Long> historyExternalMovieIds,
        List<Integer> modelHistoryIds,
        List<Long> inputIds,
        String inputName,
        String outputName
) {
    public static ModelPredictionRequestEvent create(
            Long userId,
            int topK,
            int sequenceLength,
            List<Long> historyExternalMovieIds,
            List<Integer> modelHistoryIds,
            long[] inputIds,
            String inputName,
            String outputName
    ) {
        return new ModelPredictionRequestEvent(
                UUID.randomUUID(),
                Instant.now(),
                userId,
                topK,
                sequenceLength,
                List.copyOf(historyExternalMovieIds),
                List.copyOf(modelHistoryIds),
                toList(inputIds),
                inputName,
                outputName
        );
    }

    private static List<Long> toList(long[] values) {
        return java.util.Arrays.stream(values).boxed().toList();
    }
}
