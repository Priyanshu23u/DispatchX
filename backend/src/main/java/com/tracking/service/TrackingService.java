package com.tracking.service;

import com.tracking.model.DriverState;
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

    /**
     * Stores/updates driver's latest location in Redis.
     */
    public void updateLocation(LocationUpdate update) {

        if (update == null) {
            return;
        }

        if (update.getDriverId() == null) {
            return;
        }

        redisTemplate.opsForHash()
                .put("drivers",
                        update.getDriverId(),
                        update);
    }

    /**
     * Marks driver as available again after delivery.
     */
    public void releaseDriver(String driverId) {

        LocationUpdate driver =
                (LocationUpdate) redisTemplate
                        .opsForHash()
                        .get("drivers", driverId);

        if (driver == null) {
            return;
        }

        driver.setDriverState(DriverState.AVAILABLE);

        redisTemplate.opsForHash()
                .put("drivers",
                        driverId,
                        driver);
    }

    /**
     * Returns the nearest available driver.
     */
    public LocationUpdate assignNearestDriver(
            double lat,
            double lng) {

        Map<Object, Object> drivers =
                redisTemplate.opsForHash()
                        .entries("drivers");

        LocationUpdate nearest = null;

        double minDistance = Double.MAX_VALUE;

        for (Object obj : drivers.values()) {

            LocationUpdate driver = (LocationUpdate) obj;

            // Skip unavailable drivers
            if (driver.getDriverState() != DriverState.AVAILABLE) {
                continue;
            }

            double distance =
                    calculateDistance(
                            lat,
                            lng,
                            driver.getLat(),
                            driver.getLng());

            if (distance < minDistance) {

                minDistance = distance;

                nearest = driver;
            }
        }

        if (nearest != null) {

            nearest.setDriverState(DriverState.ASSIGNED);

            redisTemplate.opsForHash()
                    .put("drivers",
                            nearest.getDriverId(),
                            nearest);
        }

        return nearest;
    }

    /**
     * Haversine distance in KM.
     */
    private double calculateDistance(
            double lat1,
            double lon1,
            double lat2,
            double lon2) {

        final double R = 6371;

        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a =
                Math.sin(dLat / 2) * Math.sin(dLat / 2)
                        + Math.cos(Math.toRadians(lat1))
                        * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2)
                        * Math.sin(dLon / 2);

        double c =
                2 * Math.atan2(
                        Math.sqrt(a),
                        Math.sqrt(1 - a));

        return R * c;
    }
}