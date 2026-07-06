package com.tracking.service;

import com.tracking.model.DriverRoute;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ActiveRouteManager {

    private final Map<String, DriverRoute> activeRoutes =
            new ConcurrentHashMap<>();

    /**
     * Register a new active delivery.
     */
    public void addRoute(DriverRoute route) {

        if(route == null)
            return;

        activeRoutes.put(route.getOrderId(), route);
    }

    /**
     * Get route by order id.
     */
    public DriverRoute getRoute(String orderId) {

        return activeRoutes.get(orderId);
    }

    /**
     * Remove completed delivery.
     */
    public void removeRoute(String orderId) {

        activeRoutes.remove(orderId);
    }

    /**
     * Check whether route exists.
     */
    public boolean contains(String orderId) {

        return activeRoutes.containsKey(orderId);
    }

    /**
     * Number of active deliveries.
     */
    public int size() {

        return activeRoutes.size();
    }

    /**
     * Remove every active route.
     */
    public void clear() {

        activeRoutes.clear();
    }

    /**
     * Read-only view of all active routes.
     */
    public Collection<DriverRoute> getRoutes() {

        return Collections.unmodifiableCollection(
                activeRoutes.values()
        );
    }

    /**
     * Internal access.
     * Used only by DriverSimulator.
     */
    protected Map<String, DriverRoute> getInternalMap() {

        return activeRoutes;
    }

}