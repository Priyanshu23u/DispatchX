package com.tracking.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "delivery_history")
public class DeliveryHistory {

    @Id
    private String orderId;

    private String driverId;

    private double totalDistance;

    private long totalTime;

    private double averageSpeed;

    private LocalDateTime startedAt;

    private LocalDateTime deliveredAt;

    public DeliveryHistory() {
    }

    public DeliveryHistory(String orderId,
                           String driverId,
                           double totalDistance,
                           long totalTime,
                           double averageSpeed,
                           LocalDateTime startedAt,
                           LocalDateTime deliveredAt) {

        this.orderId = orderId;
        this.driverId = driverId;
        this.totalDistance = totalDistance;
        this.totalTime = totalTime;
        this.averageSpeed = averageSpeed;
        this.startedAt = startedAt;
        this.deliveredAt = deliveredAt;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getDriverId() {
        return driverId;
    }

    public void setDriverId(String driverId) {
        this.driverId = driverId;
    }

    public double getTotalDistance() {
        return totalDistance;
    }

    public void setTotalDistance(double totalDistance) {
        this.totalDistance = totalDistance;
    }

    public long getTotalTime() {
        return totalTime;
    }

    public void setTotalTime(long totalTime) {
        this.totalTime = totalTime;
    }

    public double getAverageSpeed() {
        return averageSpeed;
    }

    public void setAverageSpeed(double averageSpeed) {
        this.averageSpeed = averageSpeed;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(LocalDateTime deliveredAt) {
        this.deliveredAt = deliveredAt;
    }
}