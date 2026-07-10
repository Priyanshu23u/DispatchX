package com.tracking.simulator;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DriverSimulationManager {

    private final Map<String, DriverSimulationTask> simulations =
            new ConcurrentHashMap<>();

    public void start(String orderId,
                      DriverSimulationTask task) {

        if (orderId == null || task == null) {
            throw new IllegalArgumentException(
                    "OrderId and task cannot be null.");
        }

        simulations.put(orderId, task);
    }

    public DriverSimulationTask get(String orderId) {
        return simulations.get(orderId);
    }

    public void stop(String orderId) {
        simulations.remove(orderId);
    }

    public boolean isRunning(String orderId) {
        return simulations.containsKey(orderId);
    }

    public Collection<DriverSimulationTask> getAll() {
        return Collections.unmodifiableCollection(
                simulations.values()
        );
    }

    public int activeSimulationCount() {
        return simulations.size();
    }

    public void clear() {
        simulations.clear();
    }
}