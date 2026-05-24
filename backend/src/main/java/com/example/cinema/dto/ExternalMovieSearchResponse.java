package com.example.cinema.dto;

import java.util.List;

public record ExternalMovieSearchResponse(
        int page,
        int totalPages,
        List<ExternalMovieDto> results
) {
}
