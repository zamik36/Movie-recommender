package com.example.cinema.dto;

import java.util.List;

public record MovieMatchDto(
        Integer matchScore,
        List<String> matchReasons
) {
}
