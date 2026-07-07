package com.tracking.service;

import com.tracking.entity.DeliveryHistory;
import com.tracking.entity.RoutePoint;
import com.tracking.repository.DeliveryHistoryRepository;
import com.tracking.repository.RoutePointRepository;
import org.springframework.stereotype.Service;
import com.tracking.simulator.DriverSimulationTask;
import java.time.LocalDateTime;

@Service
public class DeliveryHistoryService {

    private final DeliveryHistoryRepository historyRepository;
    private final RoutePointRepository pointRepository;

    public DeliveryHistoryService(
            DeliveryHistoryRepository historyRepository,
            RoutePointRepository pointRepository) {

        this.historyRepository = historyRepository;
        this.pointRepository = pointRepository;
    }

    public void saveRoutePoint(
            String orderId,
            double latitude,
            double longitude) {

        RoutePoint point = new RoutePoint();

        point.setOrderId(orderId);
        point.setLatitude(latitude);
        point.setLongitude(longitude);
        point.setTimestamp(LocalDateTime.now());

        pointRepository.save(point);
    }

    public void saveCompletedDelivery(
            String orderId,
            String driverId,
            DriverSimulationTask task) {

        DeliveryHistory history = new DeliveryHistory();

        history.setOrderId(orderId);
        history.setDriverId(driverId);
        history.setStartedAt(task.getStartedAt());
        history.setDeliveredAt(LocalDateTime.now());

        history.setTotalDistance(task.getTravelledDistanceMeters());

        history.setTotalTime(task.getElapsedSeconds());

        history.setAverageSpeed(
                task.getAverageSpeedMetersPerSecond());

        historyRepository.save(history);
    }
}