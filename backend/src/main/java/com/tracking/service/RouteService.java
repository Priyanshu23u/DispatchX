package com.tracking.service;

import com.tracking.model.LocationPoint;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RouteService {

    /**
     * Number of simulated GPS points.
     */
    private static final int DEFAULT_POINTS = 150;

    /**
     * Generates a route.
     *
     * Current implementation:
     * Linear interpolation.
     *
     * Future implementation:
     * OSRM.
     */
    public List<LocationPoint> generateRoute(
            double startLat,
            double startLng,
            double endLat,
            double endLng) {

        validate(startLat, startLng);
        validate(endLat, endLng);

        return generateInterpolatedRoute(
                startLat,
                startLng,
                endLat,
                endLng
        );
    }

    /**
     * Current routing implementation.
     */
    private List<LocationPoint> generateInterpolatedRoute(
            double startLat,
            double startLng,
            double endLat,
            double endLng) {

        List<LocationPoint> route =
                new ArrayList<>(DEFAULT_POINTS + 1);

        double latStep =
                (endLat - startLat) / DEFAULT_POINTS;

        double lngStep =
                (endLng - startLng) / DEFAULT_POINTS;

        for (int i = 0; i <= DEFAULT_POINTS; i++) {

            route.add(
                    new LocationPoint(
                            startLat + i * latStep,
                            startLng + i * lngStep
                    )
            );
        }

        return route;
    }

    private void validate(
            double lat,
            double lng) {

        if (lat < -90 || lat > 90) {
            throw new IllegalArgumentException(
                    "Invalid latitude : " + lat
            );
        }

        if (lng < -180 || lng > 180) {
            throw new IllegalArgumentException(
                    "Invalid longitude : " + lng
            );
        }
    }
}