package com.tracking.controller;

import com.tracking.kafka.LocationProducer;
import com.tracking.model.LocationUpdate;
import com.tracking.service.TrackingService;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/tracking")
@CrossOrigin("*")
public class TrackingController {

    private final LocationProducer producer;
    private final TrackingService trackingService;

    public TrackingController(LocationProducer producer,
                              TrackingService trackingService) {
        this.producer = producer;
        this.trackingService = trackingService;
    }

    // 🚗 Driver updates location
    @PostMapping("/update")
    public String updateLocation(@RequestBody LocationUpdate update) {

        producer.send(update);

        return "Sent to Kafka";
    }

    // 📦 Customer requests driver
    @PostMapping("/assign")
    public LocationUpdate assignDriver(
            @RequestParam double lat,
            @RequestParam double lng) {

        return trackingService.assignNearestDriver(lat, lng);
    }
}