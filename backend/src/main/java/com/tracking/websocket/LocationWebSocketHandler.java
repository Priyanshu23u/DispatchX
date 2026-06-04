package com.tracking.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LocationWebSocketHandler extends TextWebSocketHandler {

    // orderId → list of sessions (thread-safe map)
    private final Map<String, List<WebSocketSession>> orderSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {

        if (session.getUri() == null) return;

        String path = session.getUri().getPath(); // /ws/location/101
        String orderId = path.substring(path.lastIndexOf("/") + 1);

        // 🔥 FIX 3: thread-safe list
        orderSessions
            .computeIfAbsent(orderId, k -> Collections.synchronizedList(new ArrayList<>()))
            .add(session);

        System.out.println("✅ WebSocket connected for order: " + orderId);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {

        orderSessions.values().forEach(list -> list.remove(session));

        System.out.println("❌ WebSocket disconnected");
    }

    // 🔥 FIX 1: synchronized sending
    public void broadcast(String orderId, String message) {

        List<WebSocketSession> sessions = orderSessions.get(orderId);

        if (sessions != null) {
            for (WebSocketSession session : sessions) {

                if (session.isOpen()) {
                    try {
                        // 🔥 CRITICAL: prevent concurrent writes
                        synchronized (session) {
                            session.sendMessage(new TextMessage(message));
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }
}