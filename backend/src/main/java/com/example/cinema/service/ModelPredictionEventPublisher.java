package com.example.cinema.service;

import com.example.cinema.dto.ModelPredictionRequestEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class ModelPredictionEventPublisher {
    private static final Logger LOGGER = LoggerFactory.getLogger(ModelPredictionEventPublisher.class);

    private final KafkaTemplate<String, ModelPredictionRequestEvent> kafkaTemplate;
    private final String topic;

    public ModelPredictionEventPublisher(
            KafkaTemplate<String, ModelPredictionRequestEvent> kafkaTemplate,
            @Value("${app.kafka.prediction-requests-topic}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void publish(ModelPredictionRequestEvent event) {
        kafkaTemplate.send(topic, event.userId().toString(), event)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        LOGGER.warn("Could not publish model prediction request {} to Kafka", event.eventId(), exception);
                    } else {
                        LOGGER.debug("Published model prediction request {} to Kafka topic {}", event.eventId(), topic);
                    }
                });
    }
}
