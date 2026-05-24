package com.example.cinema.controller;

import com.example.cinema.dto.CollectionCategoryDto;
import com.example.cinema.service.CollectionService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/collections")
public class CollectionController {
    private final CollectionService collectionService;

    public CollectionController(CollectionService collectionService) {
        this.collectionService = collectionService;
    }

    @GetMapping("/categories")
    public List<CollectionCategoryDto> categories() {
        return collectionService.categories();
    }
}
