package com.tracking.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tracking.model.LocationPoint;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class RouteService {

    private static final int DEFAULT_POINTS = 150;
    private static final String OSRM_URL =
            "https://router.project-osrm.org/route/v1/driving/%s,%s;%s,%s?overview=full&geometries=geojson";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Generates a driving route using OSRM (real road geometry).
     * Falls back to linear interpolation if OSRM is unreachable.
     */
    public List<LocationPoint> generateRoute(
            double startLat,
            double startLng,
            double endLat,
            double endLng) {

        validate(startLat, startLng);
        validate(endLat, endLng);

        try {
            return fetchOsrmRoute(startLat, startLng, endLat, endLng);
        } catch (Exception e) {
            System.err.println("[ROUTE] OSRM unavailable, falling back to interpolation: " + e.getMessage());
            return generateInterpolatedRoute(startLat, startLng, endLat, endLng);
        }
    }

    /**
     * Fetches real road geometry from OSRM public API.
     * OSRM coordinate format is longitude,latitude (reversed from standard).
     */
    private List<LocationPoint> fetchOsrmRoute(
            double startLat,
            double startLng,
            double endLat,
            double endLng) throws Exception {

        // OSRM expects lng,lat order
        String url = String.format(OSRM_URL, startLng, startLat, endLng, endLat);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", "order-tracking-app/1.0")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("OSRM returned HTTP " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        String code = root.path("code").asText();

        if (!"Ok".equals(code)) {
            throw new RuntimeException("OSRM error code: " + code);
        }

        // Extract coordinates from GeoJSON geometry: [[lng, lat], [lng, lat], ...]
        JsonNode coordinates = root
                .path("routes")
                .get(0)
                .path("geometry")
                .path("coordinates");

        List<LocationPoint> route = new ArrayList<>(coordinates.size());
        for (JsonNode coord : coordinates) {
            double lng = coord.get(0).asDouble();
            double lat = coord.get(1).asDouble();
            route.add(new LocationPoint(lat, lng));
        }

        System.out.printf("[ROUTE] OSRM returned %d road points%n", route.size());
        return route;
    }

    /**
     * Fallback: straight-line interpolation when OSRM is unreachable.
     */
    private List<LocationPoint> generateInterpolatedRoute(
            double startLat,
            double startLng,
            double endLat,
            double endLng) {

        List<LocationPoint> route = new ArrayList<>(DEFAULT_POINTS + 1);
        double latStep = (endLat - startLat) / DEFAULT_POINTS;
        double lngStep = (endLng - startLng) / DEFAULT_POINTS;

        for (int i = 0; i <= DEFAULT_POINTS; i++) {
            route.add(new LocationPoint(
                    startLat + i * latStep,
                    startLng + i * lngStep
            ));
        }

        return route;
    }

    private void validate(double lat, double lng) {

        if (lat < -90 || lat > 90) {
            throw new IllegalArgumentException("Invalid latitude : " + lat);
        }

        if (lng < -180 || lng > 180) {
            throw new IllegalArgumentException("Invalid longitude : " + lng);
        }
    }
}