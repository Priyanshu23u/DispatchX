package com.tracking.simulator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tracking.model.DriverRoute;
import com.tracking.model.LocationPoint;
import com.tracking.model.LocationUpdate;
import com.tracking.service.ActiveRouteManager;
import com.tracking.service.TrackingService;
import com.tracking.websocket.LocationWebSocketHandler;
import jakarta.annotation.PostConstruct;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Map;

@Component
public class DriverSimulator {

    private final TrackingService trackingService;
    private final ActiveRouteManager activeRouteManager;
    private final LocationWebSocketHandler webSocketHandler;
    private final ObjectMapper objectMapper;

    public DriverSimulator(
            TrackingService trackingService,
            ActiveRouteManager activeRouteManager,
            LocationWebSocketHandler webSocketHandler,
            ObjectMapper objectMapper
    ) {
        this.trackingService = trackingService;
        this.activeRouteManager = activeRouteManager;
        this.webSocketHandler = webSocketHandler;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        System.out.println("Driver Simulator Started...");
    }

    @Scheduled(fixedRate = 1000)
    public void simulateDrivers() {

        Iterator<Map.Entry<String, DriverRoute>> iterator =
                activeRouteManager.getAllRoutes()
                        .entrySet()
                        .iterator();

        while (iterator.hasNext()) {

            DriverRoute route = iterator.next().getValue();

            if (route.isCompleted()) {

                System.out.println(
                        "Delivery Completed : "
                                + route.getOrderId()
                );

                iterator.remove();

                continue;
            }

            LocationPoint point =
                    route.nextPoint();

            if (point == null)
                continue;

            LocationUpdate update =
                    new LocationUpdate();

            update.setOrderId(
                    route.getOrderId()
            );

            update.setDriverId(
                    route.getDriverId()
            );

            update.setLat(
                    point.getLatitude()
            );

            update.setLng(
                    point.getLongitude()
            );

            trackingService.updateLocation(update);

            try {

                String json =
                        objectMapper
                                .writeValueAsString(update);

                webSocketHandler.broadcast(
                        update.getOrderId(),
                        json
                );

            } catch (Exception e) {

                e.printStackTrace();

            }

            System.out.println(
                    "Order : "
                            + route.getOrderId()
                            + "  Driver : "
                            + route.getDriverId()
                            + "  Location : "
                            + point.getLatitude()
                            + ", "
                            + point.getLongitude()
            );

        }

    }

}