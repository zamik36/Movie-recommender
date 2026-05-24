package com.example.cinema.dto;

import java.util.List;

public record TasteProfileDto(
        List<WeightedPreferenceDto> genres,
        List<WeightedPreferenceDto> countries,
        Integer yearFrom,
        Integer yearTo,
        Integer movieLengthFrom,
        Integer movieLengthTo,
        Double minimumRating,
        String type,
        List<String> reasons
) {
    public static TasteProfileDto empty() {
        return new TasteProfileDto(List.of(), List.of(), null, null, null, null, null, "movie", List.of());
    }
}
