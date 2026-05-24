package com.example.cinema.dto;

import java.util.List;

public record UserProfileDto(
        AuthUserDto user,
        long watchedCount,
        long ratedCount,
        long likedCount,
        long watchlistCount,
        List<GenrePreferenceDto> tasteProfile,
        List<MovieDto> recentHistory
) {
}
