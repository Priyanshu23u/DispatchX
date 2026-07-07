package com.tracking.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DriverRoute {

    private String orderId;
    private String driverId;
    private List<LocationPoint> points;
    private int currentIndex;

    public DriverRoute() {
        this.points = new ArrayList<>();
        this.currentIndex = 0;
    }

    public DriverRoute(String orderId,
                       String driverId,
                       List<LocationPoint> points) {
        this.orderId = orderId;
        this.driverId = driverId;
        this.points = new ArrayList<>(points);
        this.currentIndex = 0;
    }

    /**
     * Returns true if there are still route points left.
     */
    public boolean hasNext() {
        return currentIndex < points.size();
    }

    /**
     * Returns the next GPS point and advances the route.
     */
    public LocationPoint nextPoint() {

        if (!hasNext()) {
            return null;
        }

        return points.get(currentIndex++);
    }

    /**
     * Returns the current GPS point without advancing.
     */
    public LocationPoint peekCurrentPoint() {

        if (!hasNext()) {
            return null;
        }

        return points.get(currentIndex);
    }

    /**
     * Returns true when the driver has reached destination.
     */
    public boolean isCompleted() {
        return currentIndex >= points.size();
    }

    /**
     * Restart route from beginning.
     */
    public void reset() {
        currentIndex = 0;
    }

    /**
     * Remaining points.
     */
    public int getRemainingPoints() {
        return Math.max(0, points.size() - currentIndex);
    }

    /**
     * Total route size.
     */
    public int getTotalPoints() {
        return points.size();
    }

    /**
     * Completion percentage.
     */
    public double getCompletionPercentage() {

        if (points.isEmpty()) {
            return 100.0;
        }

        return (currentIndex * 100.0) / points.size();
    }

    /**
 * Returns progress from 0.0 to 1.0
 */
public double getProgress() {

    if (points.isEmpty()) {
        return 1.0;
    }

    return (double) currentIndex / points.size();
}

/**
 * Remaining distance expressed as remaining route points.
 */
public int getRemainingSteps() {
    return points.size() - currentIndex;
}

/**
 * Current travelled steps.
 */
public int getCompletedSteps() {
    return currentIndex;
}

    /**
     * Returns immutable route.
     */
    public List<LocationPoint> getPoints() {
        return Collections.unmodifiableList(points);
    }

    public void setPoints(List<LocationPoint> points) {
        this.points = new ArrayList<>(points);
        this.currentIndex = 0;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getDriverId() {
        return driverId;
    }

    public void setDriverId(String driverId) {
        this.driverId = driverId;
    }

    public int getCurrentIndex() {
        return currentIndex;
    }

    public void setCurrentIndex(int currentIndex) {

        if (currentIndex < 0) {
            this.currentIndex = 0;
        } else if (currentIndex > points.size()) {
            this.currentIndex = points.size();
        } else {
            this.currentIndex = currentIndex;
        }
    }

    @Override
    public String toString() {
        return "DriverRoute{" +
                "orderId='" + orderId + '\'' +
                ", driverId='" + driverId + '\'' +
                ", currentIndex=" + currentIndex +
                ", totalPoints=" + points.size() +
                '}';
    }
}