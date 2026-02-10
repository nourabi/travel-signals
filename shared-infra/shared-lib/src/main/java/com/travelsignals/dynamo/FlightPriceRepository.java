package com.travelsignals.dynamo;

import com.travelsignals.model.FlightPrice;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Repository for FlightPrice operations on DynamoDB.
 */
public class FlightPriceRepository {
    
    private final DynamoDbClient client;
    private final String tableName;
    
    public FlightPriceRepository() {
        this.client = DynamoDBFactory.getClient();
        this.tableName = DynamoDBFactory.getTableName();
    }
    
    public FlightPriceRepository(DynamoDbClient client, String tableName) {
        this.client = client;
        this.tableName = tableName;
    }
    
    /**
     * Save a flight price to DynamoDB.
     */
    public void save(FlightPrice flightPrice) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("route", AttributeValue.builder().s(flightPrice.getRoute()).build());
        item.put("timestamp", AttributeValue.builder().n(String.valueOf(flightPrice.getTimestamp())).build());
        item.put("origin", AttributeValue.builder().s(flightPrice.getOrigin()).build());
        item.put("destination", AttributeValue.builder().s(flightPrice.getDestination()).build());
        item.put("price", AttributeValue.builder().n(String.valueOf(flightPrice.getPrice())).build());
        item.put("currency", AttributeValue.builder().s(flightPrice.getCurrency()).build());
        
        PutItemRequest request = PutItemRequest.builder()
                .tableName(tableName)
                .item(item)
                .build();
        
        client.putItem(request);
    }
    
    /**
     * Get the latest price for a route (origin:destination).
     * Queries by route and returns the most recent timestamp.
     */
    public Optional<FlightPrice> getLatestPrice(String origin, String destination) {
        String route = origin + ":" + destination;
        
        Map<String, AttributeValue> expressionValues = new HashMap<>();
        expressionValues.put(":route", AttributeValue.builder().s(route).build());
        
        QueryRequest request = QueryRequest.builder()
                .tableName(tableName)
                .keyConditionExpression("route = :route")
                .expressionAttributeValues(expressionValues)
                .scanIndexForward(false) // Descending order (latest first)
                .limit(1)
                .build();
        
        QueryResponse response = client.query(request);
        
        if (response.items().isEmpty()) {
            return Optional.empty();
        }
        
        Map<String, AttributeValue> item = response.items().get(0);
        return Optional.of(mapToFlightPrice(item));
    }
    
    private FlightPrice mapToFlightPrice(Map<String, AttributeValue> item) {
        FlightPrice fp = new FlightPrice();
        fp.setRoute(item.get("route").s());
        fp.setOrigin(item.get("origin").s());
        fp.setDestination(item.get("destination").s());
        fp.setPrice(Double.parseDouble(item.get("price").n()));
        fp.setCurrency(item.get("currency").s());
        fp.setTimestamp(Long.parseLong(item.get("timestamp").n()));
        return fp;
    }
}
