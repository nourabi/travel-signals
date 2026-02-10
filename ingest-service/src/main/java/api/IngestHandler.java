package ingest;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.travelsignals.dynamo.FlightPriceRepository;
import com.travelsignals.model.FlightPrice;
import com.travelsignals.redis.RedisClient;
import com.travelsignals.redis.RedisKeys;
import redis.clients.jedis.Jedis;

import java.util.Map;

public class IngestHandler implements RequestHandler<Map<String, Object>, Void> {

    private final FlightPriceRepository repository = new FlightPriceRepository();

    @Override
    @SuppressWarnings("unchecked")
    public Void handleRequest(Map<String, Object> event, Context context) {
        
        // EventBridge wraps the payload in "detail"
        Map<String, Object> detail = (Map<String, Object>) event.get("detail");
        if (detail == null) {
            // Fallback for direct invocation (testing)
            detail = event;
        }

        // Read values from the event detail
        String origin = (String) detail.get("origin");
        String destination = (String) detail.get("destination");
        Number priceNum = (Number) detail.get("price");
        String currency = (String) detail.get("currency");
        Number timestampNum = (Number) detail.get("timestamp");

        // Validate required fields
        if (origin == null || destination == null || priceNum == null) {
            context.getLogger().log("ERROR: Missing required fields (origin, destination, price)\n");
            return null;
        }

        double price = priceNum.doubleValue();
        String curr = currency != null ? currency : "USD";
        long timestamp = timestampNum != null ? timestampNum.longValue() : System.currentTimeMillis() / 1000;

        context.getLogger().log("Ingesting price: " + origin + " -> " + destination + " at $" + price + " " + curr + "\n");

        // 1. Save to DynamoDB
        FlightPrice flightPrice = new FlightPrice(origin, destination, price, curr, timestamp);
        repository.save(flightPrice);
        context.getLogger().log("Saved to DynamoDB: " + flightPrice + "\n");

        // 2. Update Redis cache
        try (Jedis jedis = RedisClient.getResource()) {
            String key = RedisKeys.priceKey(origin, destination);
            // Store as JSON string
            String json = String.format("{\"price\":%.2f,\"currency\":\"%s\",\"timestamp\":%d}", price, curr, timestamp);
            jedis.set(key, json);
            // Set TTL of 1 hour
            jedis.expire(key, 3600);
            context.getLogger().log("Cached in Redis: " + key + " -> " + json + "\n");
        } catch (Exception e) {
            // Redis failure should not fail the Lambda
            context.getLogger().log("WARN: Redis cache update failed: " + e.getMessage() + "\n");
        }

        return null;
    }
}