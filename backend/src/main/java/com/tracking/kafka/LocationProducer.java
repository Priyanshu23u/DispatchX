package com.tracking.kafka;

import com.tracking.model.LocationUpdate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class LocationProducer {

    private final KafkaTemplate<String, LocationUpdate> kafkaTemplate;

    public LocationProducer(KafkaTemplate<String, LocationUpdate> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void send(LocationUpdate update) {
        kafkaTemplate.send("location-topic", update);
    }
}