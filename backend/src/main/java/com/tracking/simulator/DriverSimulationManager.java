package com.tracking.simulator;

import com.tracking.model.DriverRoute;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DriverSimulationManager {

    private final Map<String, DriverSimulationTask> simulations =
            new ConcurrentHashMap<>();

    public void start(String orderId,
                      DriverSimulationTask task) {

        simulations.put(orderId, task);
    }

    public DriverSimulationTask get(String orderId) {

        return simulations.get(orderId);
    }

    public boolean isRunning(String orderId) {

        return simulations.containsKey(orderId);
    }

    public void stop(String orderId) {

        simulations.remove(orderId);
    }

    public int activeSimulationCount() {

        return simulations.size();
    }

    public Map<String, DriverSimulationTask> getAll() {

        return simulations;
    }

}