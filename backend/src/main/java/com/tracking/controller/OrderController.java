package com.tracking.controller;

import com.tracking.entity.OrderEntity;
import com.tracking.model.OrderStatus;
import com.tracking.service.OrderService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/order")
@CrossOrigin("*")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // create + assign
    @PostMapping("/create")
    public OrderEntity create(@RequestParam String orderId,
                              @RequestParam double lat,
                              @RequestParam double lng) {
        return orderService.createAndAssign(orderId, lat, lng);
    }

    @GetMapping("/{id}")
    public OrderEntity get(@PathVariable String id) {
        return orderService.get(id);
    }

    @PostMapping("/{id}/status")
    public OrderEntity status(@PathVariable String id,
                             @RequestParam OrderStatus status) {
        return orderService.updateStatus(id, status);
    }
}