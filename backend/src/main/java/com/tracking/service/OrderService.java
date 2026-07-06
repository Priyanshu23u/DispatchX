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
     * generates a route and registers it for simulation.
     */
    public OrderEntity createAndAssign(
            String orderId,
            double customerLat,
            double customerLng) {

        // Validate Order Id
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("Order id cannot be empty.");
        }

        // Prevent duplicate orders
        if (repo.existsById(orderId)) {
            throw new IllegalArgumentException(
                    "Order already exists : " + orderId
            );
        }

        // Validate coordinates
        validateCoordinates(customerLat, customerLng);

        // Find nearest available driver
        LocationUpdate nearest =
                trackingService.assignNearestDriver(
                        customerLat,
                        customerLng
                );

        if (nearest == null) {
            throw new IllegalStateException(
                    "No available driver found."
            );
        }

        // Generate driver route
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

        System.out.println(
                "[ORDER] Order "
                        + orderId
                        + " assigned to driver "
                        + nearest.getDriverId()
        );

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

    public OrderEntity updateStatus(
            String orderId,
            OrderStatus status) {

        OrderEntity order = get(orderId);

        if (order == null) {
            return null;
        }

        order.setStatus(status);

        return repo.save(order);
    }

    public boolean exists(String orderId) {
        return repo.existsById(orderId);
    }

    public void delete(String orderId) {

        if (repo.existsById(orderId)) {
            repo.deleteById(orderId);
        }
    }

    private void validateCoordinates(
            double lat,
            double lng) {

        if (lat < -90 || lat > 90) {
            throw new IllegalArgumentException(
                    "Invalid latitude : " + lat
            );
        }

        if (lng < -180 || lng > 180) {
            throw new IllegalArgumentException(
                    "Invalid longitude : " + lng
            );
        }
    }
}