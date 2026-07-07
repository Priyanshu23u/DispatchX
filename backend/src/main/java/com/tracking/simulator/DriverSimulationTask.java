package com.tracking.simulator;

import com.tracking.model.DriverRoute;

public class DriverSimulationTask {

    private final DriverRoute route;

    private final RouteProgress progress;

    public DriverSimulationTask(DriverRoute route) {

        this.route = route;

        this.progress =
                new RouteProgress(
                        route.getTotalPoints()
                );
    }

    public DriverRoute getRoute() {

        return route;
    }

    public RouteProgress getProgress() {

        return progress;
    }

    public void advance() {

        if (!route.isCompleted()) {

            route.nextPoint();

            progress.moveNext();
        }

    }

    public boolean completed() {

        return progress.completed();
    }

}