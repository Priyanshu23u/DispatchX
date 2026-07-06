package com.tracking.service;

import com.tracking.entity.OrderEntity;
import com.tracking.model.DriverRoute;
import com.tracking.model.LocationPoint;
import com.tracking.model.LocationUpdate;
import com.tracking.model.OrderStatus;
import com.tracking.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderService {

    private final OrderRepository repo;
    private final TrackingService trackingService;
    private final RouteService routeService;
    private final ActiveRouteManager activeRouteManager;

    public OrderService(
            OrderRepository repo,
            TrackingService trackingService,
            RouteService routeService,
            ActiveRouteManager activeRouteManager
    ) {
        this.repo = repo;
        this.trackingService = trackingService;
        this.routeService = routeService;
        this.activeRouteManager = activeRouteManager;
    }

    /**
     * Creates an order, assigns the nearest driver,
     * generates a route for that driver,
     * and registers it for live simulation.
     */
    public OrderEntity createAndAssign(String orderId,
                                       double customerLat,
                                       double customerLng) {

        // Find nearest driver
        LocationUpdate nearest =
                trackingService.assignNearestDriver(
                        customerLat,
                        customerLng
                );

        if (nearest == null) {
            return null;
        }

        // Create route from driver's current position
        // to customer's location.
        List<LocationPoint> route =
                routeService.generateRoute(
                        nearest.getLat(),
                        nearest.getLng(),
                        customerLat,
                        customerLng
                );

        DriverRoute driverRoute =
                new DriverRoute(
                        orderId,
                        nearest.getDriverId(),
                        route
                );

        // Register active delivery
        activeRouteManager.addRoute(driverRoute);

        // Persist order
        OrderEntity order = new OrderEntity();

        order.setOrderId(orderId);
        order.setCustomerLat(customerLat);
        order.setCustomerLng(customerLng);
        order.setDriverId(nearest.getDriverId());
        order.setStatus(OrderStatus.ASSIGNED);

        return repo.save(order);
    }

    public OrderEntity get(String orderId) {
        return repo.findById(orderId).orElse(null);
    }

    public OrderEntity updateStatus(String orderId,
                                    OrderStatus status) {

        OrderEntity order = get(orderId);

        if (order == null) {
            return null;
        }

        order.setStatus(status);

        return repo.save(order);
    }

}