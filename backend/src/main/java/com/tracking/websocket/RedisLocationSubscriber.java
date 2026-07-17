package com.tracking.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisLocationSubscriber implements MessageListener {

    private final LocationWebSocketHandler webSocketHandler;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RedisLocationSubscriber(
            LocationWebSocketHandler webSocketHandler, 
            RedisTemplate<String, Object> redisTemplate) {
        this.webSocketHandler = webSocketHandler;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            // Deserialize using the template value serializer to reverse Jackson wrapping quotes
            String body = (String) redisTemplate.getValueSerializer().deserialize(message.getBody());
            
            if (body != null) {
                JsonNode node = objectMapper.readTree(body);
                String orderId = node.path("orderId").asText();
                if (orderId != null && !orderId.isEmpty()) {
                    webSocketHandler.broadcastLocal(orderId, body);
                }
            }
        } catch (Exception e) {
            System.err.println("[REDIS-SUB] Failed to process location broadcast: " + e.getMessage());
        }
    }
}
