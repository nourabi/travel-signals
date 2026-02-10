package api;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.travelsignals.dynamo.FlightPriceRepository;
import com.travelsignals.model.FlightPrice;
import com.travelsignals.redis.RedisClient;
import com.travelsignals.redis.RedisKeys;
import redis.clients.jedis.Jedis;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class GetPriceHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final FlightPriceRepository repository = new FlightPriceRepository();

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent input, Context context) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");

        Map<String, String> queryParams = input.getQueryStringParameters();
        
        // Validate query parameters
        if (queryParams == null || !queryParams.containsKey("origin") || !queryParams.containsKey("destination")) {
            return buildResponse(400, headers, "{\"error\": \"Missing required query parameters: origin, destination\"}");
        }

        String origin = queryParams.get("origin");
        String destination = queryParams.get("destination");
        context.getLogger().log("GetPriceHandler: " + origin + " -> " + destination + "\n");

        // 1. Try Redis cache first
        String cachedValue = null;
        try (Jedis jedis = RedisClient.getResource()) {
            String key = RedisKeys.priceKey(origin, destination);
            cachedValue = jedis.get(key);
            if (cachedValue != null) {
                context.getLogger().log("Cache HIT: " + key + "\n");
                return buildResponse(200, headers, cachedValue);
            }
            context.getLogger().log("Cache MISS: " + key + "\n");
        } catch (Exception e) {
            // Redis failure - continue to DynamoDB
            context.getLogger().log("WARN: Redis lookup failed: " + e.getMessage() + "\n");
        }

        // 2. Fallback to DynamoDB
        Optional<FlightPrice> priceOpt = repository.getLatestPrice(origin, destination);
        
        if (priceOpt.isEmpty()) {
            return buildResponse(404, headers, "{\"error\": \"No price found for route " + origin + " -> " + destination + "\"}");
        }

        FlightPrice fp = priceOpt.get();
        String json = String.format(
            "{\"origin\":\"%s\",\"destination\":\"%s\",\"price\":%.2f,\"currency\":\"%s\",\"timestamp\":%d}",
            fp.getOrigin(), fp.getDestination(), fp.getPrice(), fp.getCurrency(), fp.getTimestamp()
        );

        // 3. Cache the result in Redis for next time
        try (Jedis jedis = RedisClient.getResource()) {
            String key = RedisKeys.priceKey(origin, destination);
            jedis.set(key, json);
            jedis.expire(key, 3600); // 1 hour TTL
            context.getLogger().log("Cached result in Redis: " + key + "\n");
        } catch (Exception e) {
            context.getLogger().log("WARN: Redis cache write failed: " + e.getMessage() + "\n");
        }

        return buildResponse(200, headers, json);
    }

    private APIGatewayProxyResponseEvent buildResponse(int statusCode, Map<String, String> headers, String body) {
        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();
        response.setStatusCode(statusCode);
        response.setHeaders(headers);
        response.setBody(body);
        return response;
    }
}