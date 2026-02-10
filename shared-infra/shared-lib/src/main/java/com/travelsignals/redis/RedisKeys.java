package com.travelsignals.redis;

public class RedisKeys {

    // Prefix for flight prices
    private static final String PRICE_PREFIX = "price";

    /**
     * Generates a Redis key for a flight price between an origin and destination
     * Example: price:JFK:LHR
     */
    public static String priceKey(String origin, String destination) {
        return PRICE_PREFIX + ":" + origin + ":" + destination;
    }

    /**
     * Key for caching last scrape timestamp
     */
    public static String lastScrapeKey(String origin, String destination) {
        return "last_scrape:" + origin + ":" + destination;
    }
}
