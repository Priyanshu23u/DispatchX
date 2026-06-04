package com.tracking.service;

import com.tracking.model.LocationUpdate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class TrackingService {

    private final RedisTemplate<String, Object> redisTemplate;

    public TrackingService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // 🚗 Store driver location
    public void updateLocation(LocationUpdate update) {

        if (update.getDriverId() != null) {
            redisTemplate.opsForHash()
                    .put("drivers", update.getDriverId(), update);
        }
    }

    // 🎯 Find nearest driver
    public LocationUpdate assignNearestDriver(double lat, double lng) {

        Map<Object, Object> drivers =
                redisTemplate.opsForHash().entries("drivers");

        LocationUpdate nearest = null;
        double minDistance = Double.MAX_VALUE;

        for (Object obj : drivers.values()) {

            LocationUpdate driver = (LocationUpdate) obj;

            if (!driver.isAvailable()) continue;

            double dist = calculateDistance(
                    lat, lng,
                    driver.getLat(), driver.getLng()
            );

            if (dist < minDistance) {
                minDistance = dist;
                nearest = driver;
            }
        }

        if (nearest != null) {
            nearest.setAvailable(false);

            redisTemplate.opsForHash()
                    .put("drivers", nearest.getDriverId(), nearest);
        }

        return nearest;
    }

    // 📏 Haversine formula
    private double calculateDistance(double lat1, double lon1,
                                     double lat2, double lon2) {

        double R = 6371; // km

        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a =
                Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) *
                Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return R * c;
    }
}