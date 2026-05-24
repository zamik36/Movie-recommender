package com.example.cinema.dto;

import java.util.List;

public record CollectionCategoryDto(
        String id,
        String title,
        String subtitle,
        String genre,
        List<MovieDto> movies
) {
}
