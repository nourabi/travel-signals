package redis;

public class RedisKeys {

    // Prefix for flight prices
    private static final String PRICE_PREFIX = "price";

    /**
     * Generates a Redis key for a flight price between an origin and destination
     * Example: price:JFK:LHR
     *
     * @param origin      3-letter airport code
     * @param destination 3-letter airport code
     * @return Redis key string
     */
    public static String priceKey(String origin, String destination) {
        return PRICE_PREFIX + ":" + origin + ":" + destination;
    }

    /**
     * Optional: key for caching other info, e.g., availability or last scrape timestamp
     */
    public static String lastScrapeKey(String origin, String destination) {
        return "last_scrape:" + origin + ":" + destination;
    }
}
