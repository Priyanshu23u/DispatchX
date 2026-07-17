package com.tracking.simulator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tracking.model.DriverRoute;
import com.tracking.model.LocationPoint;
import com.tracking.model.LocationUpdate;
import com.tracking.service.TrackingService;
import com.tracking.service.OrderService;
import com.tracking.model.OrderStatus;
import com.tracking.model.DriverState;
import com.tracking.websocket.LocationWebSocketHandler;
import jakarta.annotation.PostConstruct;
import com.tracking.service.DeliveryHistoryService;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DriverSimulator {

    private final TrackingService trackingService;
    private final DriverSimulationManager simulationManager;
    private final LocationWebSocketHandler webSocketHandler;
    private final ObjectMapper objectMapper;
    private final DeliveryHistoryService deliveryHistoryService;
    private final OrderService orderService;

    public DriverSimulator(
            TrackingService trackingService,
            DriverSimulationManager simulationManager,
            LocationWebSocketHandler webSocketHandler,
            DeliveryHistoryService deliveryHistoryService,
            OrderService orderService,
            ObjectMapper objectMapper) {

        this.trackingService = trackingService;
        this.simulationManager = simulationManager;
        this.webSocketHandler = webSocketHandler;
        this.objectMapper = objectMapper;
        this.deliveryHistoryService = deliveryHistoryService;
        this.orderService = orderService;
    }   

    @PostConstruct
    public void init() {
        System.out.println("[SIMULATOR] Driver simulator started");
        try {
            LocationUpdate driver1 = new LocationUpdate();
            driver1.setDriverId("driver-1");
            driver1.setLat(12.9716);
            driver1.setLng(77.5946);
            driver1.setDriverState(com.tracking.model.DriverState.AVAILABLE);
            trackingService.updateLocation(driver1);

            LocationUpdate driver2 = new LocationUpdate();
            driver2.setDriverId("driver-2");
            driver2.setLat(12.9300);
            driver2.setLng(77.5500);
            driver2.setDriverState(com.tracking.model.DriverState.AVAILABLE);
            trackingService.updateLocation(driver2);

            System.out.println("[SIMULATOR] Seeded mock drivers (driver-1, driver-2) in Redis");
        } catch (Exception e) {
            System.err.println("[SIMULATOR] Failed to seed mock drivers: " + e.getMessage());
        }
    }

    @Scheduled(fixedRate = 1000)
    public void simulateDrivers() {

        List<DriverSimulationTask> activeTasks = new ArrayList<>(simulationManager.getAll());
        List<String> completedOrderIds = new ArrayList<>();

        for (DriverSimulationTask task : activeTasks) {
            DriverRoute route = task.getRoute();

            if (task.completed()) {
                trackingService.releaseDriver(route.getDriverId());
                deliveryHistoryService.saveCompletedDelivery(route.getOrderId(), route.getDriverId(), task);
                
                // Update Order Status in Database
                try {
                    orderService.updateStatus(route.getOrderId(), OrderStatus.DELIVERED);
                } catch (Exception e) {
                    System.err.println("[SIMULATOR] Failed to update order status to DELIVERED: " + e.getMessage());
                }

                // Broadcast final location update with DELIVERED state
                try {
                    LocationUpdate update = new LocationUpdate();
                    update.setOrderId(route.getOrderId());
                    update.setDriverId(route.getDriverId());
                    update.setDriverState(DriverState.DELIVERED);
                    
                    if (!route.getPoints().isEmpty()) {
                        LocationPoint lastPoint = route.getPoints().get(route.getPoints().size() - 1);
                        update.setLat(lastPoint.getLatitude());
                        update.setLng(lastPoint.getLongitude());
                    }
                    
                    String json = objectMapper.writeValueAsString(update);
                    webSocketHandler.broadcast(route.getOrderId(), json);
                } catch (Exception e) {
                    System.err.println("[SIMULATOR] Failed to broadcast final DELIVERED state: " + e.getMessage());
                }

                System.out.println("[SIMULATOR] Delivery completed : " + route.getOrderId());
                completedOrderIds.add(route.getOrderId());
                continue;
            }

            task.advance();
            LocationPoint point = task.getCurrentPoint();

            if (point == null) {
                continue;
            }

            LocationUpdate update = new LocationUpdate();
            update.setOrderId(route.getOrderId());
            update.setDriverId(route.getDriverId());
            update.setLat(point.getLatitude());
            update.setLng(point.getLongitude());
            update.setDriverState(DriverState.DELIVERING);

            trackingService.updateLocation(update);
            deliveryHistoryService.saveRoutePoint(route.getOrderId(), point.getLatitude(), point.getLongitude());

            System.out.printf("[ROUTE] Order=%s Progress=%.2f%% Remaining=%d%n",
                route.getOrderId(),
                route.getCompletionPercentage(),
                route.getRemainingSteps()
            );

            try {
                String json = objectMapper.writeValueAsString(update);
                webSocketHandler.broadcast(route.getOrderId(), json);
            } catch (Exception e) {
                e.printStackTrace();
            }

            System.out.println("[SIMULATOR] Driver " + route.getDriverId() + " -> (" + point.getLatitude() + ", " + point.getLongitude() + ")");
        }

        // Cleanup completed tasks
        for (String orderId : completedOrderIds) {
            simulationManager.stop(orderId);
        }
    }
}