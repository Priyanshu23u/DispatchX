package com.tracking.simulator;

public class RouteProgress {

    private int currentPoint;

    private int totalPoints;

    public RouteProgress(int totalPoints) {

        this.totalPoints = totalPoints;
    }

    public void moveNext() {

        if (currentPoint < totalPoints) {

            currentPoint++;
        }

    }

    public int getCurrentPoint() {

        return currentPoint;
    }

    public int getRemainingPoints() {

        return totalPoints - currentPoint;
    }

    public boolean completed() {

        return currentPoint >= totalPoints;
    }

    public double percentage() {

        if (totalPoints == 0) {

            return 100;
        }

        return currentPoint * 100.0 / totalPoints;
    }

}