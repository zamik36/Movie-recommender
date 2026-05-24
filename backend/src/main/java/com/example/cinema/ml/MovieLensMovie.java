package com.example.cinema.ml;

import java.util.List;

public record MovieLensMovie(
        Long movieId,
        String title,
        List<String> genres
) {
}
