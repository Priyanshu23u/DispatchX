package com.tracking.service;

import com.tracking.model.DriverRoute;
import org.springframework.stereotype.Service;

@Service
public class ETAService {

    /**
     * One simulator step = one second.
     *
     * Later this will use actual distance and speed.
     */
    private static final int SECONDS_PER_POINT = 1;

    /**
     * Remaining ETA in seconds.
     */
    public int calculateRemainingSeconds(
            DriverRoute route) {

        if (route == null || route.isCompleted()) {
            return 0;
        }

        return route.getRemainingPoints()
                * SECONDS_PER_POINT;
    }

    /**
     * ETA formatted as mm:ss
     */
    public String formatETA(
            DriverRoute route) {

        int totalSeconds =
                calculateRemainingSeconds(route);

        int minutes = totalSeconds / 60;

        int seconds = totalSeconds % 60;

        return String.format(
                "%02d:%02d",
                minutes,
                seconds
        );
    }
}