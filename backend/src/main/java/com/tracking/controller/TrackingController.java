package com.tracking.controller;

import com.tracking.kafka.LocationProducer;
import com.tracking.model.LocationUpdate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/tracking")
@CrossOrigin("*")
public class TrackingController {

    private final LocationProducer producer;

    public TrackingController(LocationProducer producer) {
        this.producer = producer;
    }

    // 🚗 Driver updates location
    @PostMapping("/update")
    public String updateLocation(@RequestBody LocationUpdate update) {
        producer.send(update);
        return "Sent to Kafka";
    }
}