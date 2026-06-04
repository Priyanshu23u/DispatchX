package com.tracking.simulator;

import com.tracking.model.LocationUpdate;
import com.tracking.service.TrackingService;
import com.tracking.websocket.LocationWebSocketHandler;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Random;

@Component
public class DriverSimulator {

    private final TrackingService trackingService;
    private final LocationWebSocketHandler webSocketHandler;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Random random = new Random();

    public DriverSimulator(TrackingService trackingService,
                           LocationWebSocketHandler webSocketHandler) {
        this.trackingService = trackingService;
        this.webSocketHandler = webSocketHandler;
    }

    @Scheduled(fixedRate = 3000)
    public void simulate() throws Exception {

        LocationUpdate update = new LocationUpdate();

        update.setOrderId("101");

        // simulate multiple drivers
        String[] drivers = {"D1", "D2", "D3"};
        String driverId = drivers[random.nextInt(drivers.length)];

        update.setDriverId(driverId);

        double lat = 12.9716 + random.nextDouble() / 100;
        double lng = 77.5946 + random.nextDouble() / 100;

        update.setLat(lat);
        update.setLng(lng);

        trackingService.updateLocation(update);

        String json = objectMapper.writeValueAsString(update);

        webSocketHandler.broadcast(update.getOrderId(), json);

        System.out.println("Simulated: " + json);
    }
}