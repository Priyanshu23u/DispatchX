package com.tracking.model;

import java.io.Serializable;

public class LocationUpdate implements Serializable {

    private String orderId;
    private String driverId;
    private double lat;
    private double lng;
    private boolean available = true;

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getDriverId() { return driverId; }
    public void setDriverId(String driverId) { this.driverId = driverId; }

    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }

    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}