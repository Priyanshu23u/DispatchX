package com.tracking.service;

import com.tracking.model.LocationPoint;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RouteService {

    /**
     * Creates a straight-line route between two GPS points.
     * Later this implementation will be replaced with OSRM.
     */
    public List<LocationPoint> generateRoute(
            double startLat,
            double startLng,
            double endLat,
            double endLng) {

        int totalPoints = 150;

        List<LocationPoint> route = new ArrayList<>();

        double latStep =
                (endLat - startLat) / totalPoints;

        double lngStep =
                (endLng - startLng) / totalPoints;

        for (int i = 0; i <= totalPoints; i++) {

            double lat =
                    startLat + i * latStep;

            double lng =
                    startLng + i * lngStep;

            route.add(new LocationPoint(lat, lng));
        }

        return route;
    }
}