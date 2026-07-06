package com.tracking.model;

import java.io.Serializable;

public class LocationUpdate implements Serializable {

    private String orderId;
    private String driverId;

    private double lat;
    private double lng;

    private DriverState driverState = DriverState.AVAILABLE;

    public LocationUpdate() {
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

    public double getLat() {
        return lat;
    }

    public void setLat(double lat) {
        this.lat = lat;
    }

    public double getLng() {
        return lng;
    }

    public void setLng(double lng) {
        this.lng = lng;
    }

    public DriverState getDriverState() {
        return driverState;
    }

    public void setDriverState(DriverState driverState) {
        this.driverState = driverState;
    }

    /**
     * Backward compatibility with existing code.
     */
    public boolean isAvailable() {
        return driverState == DriverState.AVAILABLE;
    }

    /**
     * Backward compatibility with existing code.
     */
    public void setAvailable(boolean available) {

        this.driverState = available
                ? DriverState.AVAILABLE
                : DriverState.ASSIGNED;
    }

    @Override
    public String toString() {
        return "LocationUpdate{" +
                "orderId='" + orderId + '\'' +
                ", driverId='" + driverId + '\'' +
                ", lat=" + lat +
                ", lng=" + lng +
                ", driverState=" + driverState +
                '}';
    }
}