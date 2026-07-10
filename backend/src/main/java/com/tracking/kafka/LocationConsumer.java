package com.tracking.kafka;

import com.tracking.model.LocationUpdate;
import com.tracking.service.TrackingService;
import com.tracking.websocket.LocationWebSocketHandler;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class LocationConsumer {

    private final TrackingService trackingService;
    private final LocationWebSocketHandler webSocketHandler;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper mapper = new ObjectMapper();
    private static final double EPSILON = 0.000001;

    public LocationConsumer(TrackingService trackingService,
                            LocationWebSocketHandler webSocketHandler,
                            RedisTemplate<String, Object> redisTemplate) {
        this.trackingService = trackingService;
        this.webSocketHandler = webSocketHandler;
        this.redisTemplate = redisTemplate;
    }

    @KafkaListener(topics = "location-topic", groupId = "tracking-group")
    public void consume(LocationUpdate update) throws Exception {
        if (update.getDriverId() == null) {
            update.setDriverId("driver-" + (update.getOrderId() != null ? update.getOrderId() : "default"));
        }

        System.out.println("🔥 Kafka received: " + update.getDriverId());

        // 🧠 Idempotency check (avoid duplicate updates)
        LocationUpdate last = (LocationUpdate) redisTemplate
                .opsForHash()
                .get("drivers", update.getDriverId());

        if (last != null &&
            Math.abs(last.getLat() - update.getLat()) < EPSILON &&
            Math.abs(last.getLng() - update.getLng()) < EPSILON) {
            return;
        }

        // store in Redis
        trackingService.updateLocation(update);

        // push to frontend
        String json = mapper.writeValueAsString(update);
        webSocketHandler.broadcast(update.getOrderId(), json);
    }
}