package com.tracking.service;

import com.tracking.entity.OrderEntity;
import com.tracking.model.LocationUpdate;
import com.tracking.model.OrderStatus;
import com.tracking.repository.OrderRepository;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private final OrderRepository repo;
    private final TrackingService trackingService;

    public OrderService(OrderRepository repo, TrackingService trackingService) {
        this.repo = repo;
        this.trackingService = trackingService;
    }

    // Create + assign nearest driver
    public OrderEntity createAndAssign(String orderId, double lat, double lng) {

        LocationUpdate nearest = trackingService.assignNearestDriver(lat, lng);
        if (nearest == null) return null;

        OrderEntity order = new OrderEntity();
        order.setOrderId(orderId);
        order.setCustomerLat(lat);
        order.setCustomerLng(lng);
        order.setDriverId(nearest.getDriverId());
        order.setStatus(OrderStatus.ASSIGNED);

        return repo.save(order);
    }

    public OrderEntity get(String orderId) {
        return repo.findById(orderId).orElse(null);
    }

    public OrderEntity updateStatus(String orderId, OrderStatus status) {
        OrderEntity o = get(orderId);
        if (o == null) return null;
        o.setStatus(status);
        return repo.save(o);
    }
}