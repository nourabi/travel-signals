package com.travelsignals.model;

/**
 * Represents a flight price record.
 * route = "ORIGIN:DESTINATION" (e.g., "JFK:LHR")
 * timestamp = Unix epoch in seconds
 */
public class FlightPrice {
    private String route;
    private String origin;
    private String destination;
    private double price;
    private String currency;
    private long timestamp;
    
    public FlightPrice() {}
    
    public FlightPrice(String origin, String destination, double price, String currency, long timestamp) {
        this.origin = origin;
        this.destination = destination;
        this.route = origin + ":" + destination;
        this.price = price;
        this.currency = currency;
        this.timestamp = timestamp;
    }
    
    // Getters and Setters
    public String getRoute() {
        return route;
    }
    
    public void setRoute(String route) {
        this.route = route;
    }
    
    public String getOrigin() {
        return origin;
    }
    
    public void setOrigin(String origin) {
        this.origin = origin;
        updateRoute();
    }
    
    public String getDestination() {
        return destination;
    }
    
    public void setDestination(String destination) {
        this.destination = destination;
        updateRoute();
    }
    
    public double getPrice() {
        return price;
    }
    
    public void setPrice(double price) {
        this.price = price;
    }
    
    public String getCurrency() {
        return currency;
    }
    
    public void setCurrency(String currency) {
        this.currency = currency;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
    
    private void updateRoute() {
        if (origin != null && destination != null) {
            this.route = origin + ":" + destination;
        }
    }
    
    @Override
    public String toString() {
        return "FlightPrice{" +
                "route='" + route + '\'' +
                ", price=" + price +
                ", currency='" + currency + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}
