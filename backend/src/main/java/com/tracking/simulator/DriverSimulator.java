package com.tracking.simulator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tracking.model.DriverRoute;
import com.tracking.model.LocationPoint;
import com.tracking.model.LocationUpdate;
import com.tracking.service.ActiveRouteManager;
import com.tracking.service.TrackingService;
import com.tracking.websocket.LocationWebSocketHandler;
import jakarta.annotation.PostConstruct;
import com.tracking.service.DeliveryHistoryService;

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
    private final DeliveryHistoryService deliveryHistoryService;

    public DriverSimulator(
            TrackingService trackingService,
            ActiveRouteManager activeRouteManager,
            LocationWebSocketHandler webSocketHandler,
            DeliveryHistoryService deliveryHistoryService,
            ObjectMapper objectMapper) {

        this.trackingService = trackingService;
        this.activeRouteManager = activeRouteManager;
        this.webSocketHandler = webSocketHandler;
        this.objectMapper = objectMapper;
        this.deliveryHistoryService = deliveryHistoryService;
    }   

    @PostConstruct
    public void init() {
        System.out.println("[SIMULATOR] Driver simulator started");
    }

    @Scheduled(fixedRate = 1000)
    public void simulateDrivers() {

        Iterator<Map.Entry<String, DriverRoute>> iterator =
                activeRouteManager
                        .getInternalMap()
                        .entrySet()
                        .iterator();

        while (iterator.hasNext()) {

            DriverRoute route = iterator.next().getValue();

            if (route.isCompleted()) {

                trackingService.releaseDriver(
                        route.getDriverId()
                );
                deliveryHistoryService.completeDelivery(
        
);

                System.out.println(
                        "[SIMULATOR] Delivery completed : "
                                + route.getOrderId()
                );

                iterator.remove();

                continue;
            }

            LocationPoint point = route.nextPoint();

            if (point == null) {
                continue;
            }

            LocationUpdate update = new LocationUpdate();

            update.setOrderId(route.getOrderId());
            update.setDriverId(route.getDriverId());
            update.setLat(point.getLatitude());
            update.setLng(point.getLongitude());

            trackingService.updateLocation(update);
            deliveryHistoryService.saveRoutePoint(
        route.getOrderId(),
        point.getLatitude(),
        point.getLongitude()
);
            System.out.printf(
        "[ROUTE] Order=%s Progress=%.2f%% Remaining=%d%n",
        route.getOrderId(),
        route.getCompletionPercentage(),
        route.getRemainingSteps()
);

            try {

                String json =
                        objectMapper.writeValueAsString(update);

                webSocketHandler.broadcast(
                        route.getOrderId(),
                        json
                );

            } catch (Exception e) {

                e.printStackTrace();

            }

            System.out.println(
                    "[SIMULATOR] Driver "
                            + route.getDriverId()
                            + " -> ("
                            + point.getLatitude()
                            + ", "
                            + point.getLongitude()
                            + ")"
            );
        }
    }
}