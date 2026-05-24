package com.example.cinema.repository;

import com.example.cinema.entity.WatchEvent;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WatchEventRepository extends JpaRepository<WatchEvent, Long> {
    @EntityGraph(attributePaths = "movie")
    List<WatchEvent> findByUserIdOrderByCreatedAtAsc(Long userId);

    @EntityGraph(attributePaths = "movie")
    List<WatchEvent> findByUserIdAndEventTypeOrderByCreatedAtDesc(Long userId, String eventType);

    long countByUserIdAndEventType(Long userId, String eventType);
}
