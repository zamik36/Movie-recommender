package com.example.cinema.service;

import com.example.cinema.dto.RecommendationFeatureVector;
import java.util.List;

public interface RecommendationRankingModel {
    boolean available();

    List<Double> score(List<RecommendationFeatureVector> features);
}
