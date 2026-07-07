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

    private final OrderRepository repository;
    private final TrackingService trackingService;
    private final RouteService routeService;
    private final ActiveRouteManager activeRouteManager;

    public OrderService(
            OrderRepository repository,
            TrackingService trackingService,
            RouteService routeService,
            ActiveRouteManager activeRouteManager) {

        this.repository = repository;
        this.trackingService = trackingService;
        this.routeService = routeService;
        this.activeRouteManager = activeRouteManager;
    }

    public OrderEntity createAndAssign(
            String orderId,
            double pickupLat,
            double pickupLng,
            double deliveryLat,
            double deliveryLng) {

        validateCoordinates(pickupLat, pickupLng);
        validateCoordinates(deliveryLat, deliveryLng);

        if (repository.existsById(orderId)) {
            throw new IllegalArgumentException(
                    "Order already exists : " + orderId);
        }

        LocationUpdate driver =
                trackingService.assignNearestDriver(
                        pickupLat,
                        pickupLng);

        if (driver == null) {
            throw new IllegalStateException(
                    "No available driver found.");
        }

        List<LocationPoint> route =
                routeService.generateRoute(
                        pickupLat,
                        pickupLng,
                        deliveryLat,
                        deliveryLng);

        DriverRoute driverRoute =
                new DriverRoute(
                        orderId,
                        driver.getDriverId(),
                        route);

        activeRouteManager.addRoute(driverRoute);

        OrderEntity order = new OrderEntity();

        order.setOrderId(orderId);
        order.setDriverId(driver.getDriverId());

        order.setPickupLat(pickupLat);
        order.setPickupLng(pickupLng);

        order.setDeliveryLat(deliveryLat);
        order.setDeliveryLng(deliveryLng);

        order.setStatus(OrderStatus.ASSIGNED);

        return repository.save(order);
    }

    public OrderEntity get(String orderId) {
        return repository.findById(orderId).orElse(null);
    }

    public List<OrderEntity> getAll() {
        return repository.findAll();
    }

    public OrderEntity updateStatus(
            String orderId,
            OrderStatus status) {

        OrderEntity order = get(orderId);

        if (order == null) {
            return null;
        }

        order.setStatus(status);

        return repository.save(order);
    }

    public void delete(String orderId) {

        activeRouteManager.removeRoute(orderId);

        repository.deleteById(orderId);
    }

    private void validateCoordinates(
            double latitude,
            double longitude) {

        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException(
                    "Invalid latitude : " + latitude);
        }

        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException(
                    "Invalid longitude : " + longitude);
        }
    }
}