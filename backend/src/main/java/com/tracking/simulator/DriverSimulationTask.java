package com.tracking.simulator;

import com.tracking.model.DriverRoute;
import com.tracking.model.LocationPoint;
import com.tracking.util.DistanceUtil;

import java.time.LocalDateTime;

public class DriverSimulationTask {

    private final DriverRoute route;

    private final RouteProgress progress;

    private final LocalDateTime startedAt;

    private long elapsedSeconds;

    private double travelledDistanceMeters;

    private LocationPoint previousPoint;

    public DriverSimulationTask(DriverRoute route) {

        this.route = route;
        this.progress = new RouteProgress(route.getTotalPoints());
        this.startedAt = LocalDateTime.now();
    }

    public DriverRoute getRoute() {
        return route;
    }

    public RouteProgress getProgress() {
        return progress;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public long getElapsedSeconds() {
        return elapsedSeconds;
    }

    public double getTravelledDistanceMeters() {
        return travelledDistanceMeters;
    }

    public double getAverageSpeedMetersPerSecond() {

        if (elapsedSeconds == 0) {
            return 0;
        }

        return travelledDistanceMeters / elapsedSeconds;
    }

    public LocationPoint getCurrentPoint() {
        return route.peekCurrentPoint();
    }

    public boolean completed() {
        return route.isCompleted();
    }

    public void advance() {

        if (route.isCompleted()) {
            return;
        }

        LocationPoint current = route.nextPoint();

        if (previousPoint != null && current != null) {

            travelledDistanceMeters +=
                    DistanceUtil.distanceMeters(
                            previousPoint.getLatitude(),
                            previousPoint.getLongitude(),
                            current.getLatitude(),
                            current.getLongitude());
        }

        previousPoint = current;

        elapsedSeconds++;

        progress.moveNext();
    }
}