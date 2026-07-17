package com.tracking.service;

import com.tracking.model.DriverState;
import com.tracking.model.LocationUpdate;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands.GeoRadiusCommandArgs;
import org.springframework.data.redis.connection.RedisGeoCommands.GeoLocation;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class TrackingService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final RedissonClient redissonClient;

    public TrackingService(RedisTemplate<String, Object> redisTemplate, RedissonClient redissonClient) {
        this.redisTemplate = redisTemplate;
        this.redissonClient = redissonClient;
    }

    public void updateLocation(LocationUpdate update) {
        if (update == null || update.getDriverId() == null) {
            return;
        }
        
        // 1. Store the full metadata in the hash map
        redisTemplate.opsForHash().put("drivers", update.getDriverId(), update);

        // 2. Synchronize the Geospatial search index
        if (update.getDriverState() == DriverState.AVAILABLE) {
            // Note: Redis Geo expects Point(longitude, latitude)
            redisTemplate.opsForGeo().add(
                "drivers:geo", 
                new Point(update.getLng(), update.getLat()), 
                update.getDriverId()
            );
        } else {
            // If they are offline or busy, remove them from geospatial index search pool
            redisTemplate.opsForZSet().remove("drivers:geo", update.getDriverId());
        }
    }

    public void releaseDriver(String driverId) {
        if (driverId == null) {
            return;
        }
        LocationUpdate driver = (LocationUpdate) redisTemplate.opsForHash().get("drivers", driverId);
        if (driver == null) {
            return;
        }
        driver.setDriverState(DriverState.AVAILABLE);
        redisTemplate.opsForHash().put("drivers", driverId, driver);

        // Add back to geo search index
        redisTemplate.opsForGeo().add(
            "drivers:geo", 
            new Point(driver.getLng(), driver.getLat()), 
            driverId
        );
    }

    public LocationUpdate assignNearestDriver(double lat, double lng) {
        // Query top 5 nearest candidates to handle parallel locks/concurrency gracefully
        Circle searchRegion = new Circle(new Point(lng, lat), new Distance(50, Metrics.KILOMETERS));
        GeoRadiusCommandArgs args = GeoRadiusCommandArgs.newGeoRadiusArgs()
            .includeCoordinates()
            .sortAscending()
            .limit(5);

        GeoResults<GeoLocation<Object>> results = redisTemplate.opsForGeo()
            .radius("drivers:geo", searchRegion, args);

        if (results == null || results.getContent().isEmpty()) {
            System.out.println("[ASSIGNMENT] No available drivers within 50km radius.");
            return null;
        }

        // Iterate through candidates and try to acquire a distributed lock
        for (GeoResult<GeoLocation<Object>> result : results.getContent()) {
            String driverId = (String) result.getContent().getName();
            String lockKey = "lock:driver:" + driverId;
            RLock lock = redissonClient.getLock(lockKey);

            try {
                // Try to acquire distributed lock (Wait 2s, Lease 5s)
                if (lock.tryLock(2, 5, TimeUnit.SECONDS)) {
                    try {
                        // Double check driver state inside critical locked section
                        LocationUpdate driver = (LocationUpdate) redisTemplate.opsForHash().get("drivers", driverId);
                        if (driver != null && driver.getDriverState() == DriverState.AVAILABLE) {
                            // Atomically assign driver
                            driver.setDriverState(DriverState.ASSIGNED);
                            redisTemplate.opsForHash().put("drivers", driverId, driver);
                            
                            // Remove from searchable pool
                            redisTemplate.opsForZSet().remove("drivers:geo", driverId);

                            System.out.printf("[ASSIGNMENT-DISTRIBUTED] Driver %s assigned successfully (Distance: %.2f km)%n", 
                                driverId, result.getDistance().getValue());

                            return driver;
                        }
                    } finally {
                        lock.unlock();
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("[ASSIGNMENT-LOCK] Interrupted while acquiring lock for driver: " + driverId);
            }
        }

        System.out.println("[ASSIGNMENT] All nearby candidates are busy or locked.");
        return null;
    }
}