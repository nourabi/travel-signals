package com.travelsignals.dynamo;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class DynamoDBFactory {
    
    private static DynamoDbClient client;
    
    static {
        String region = System.getenv("AWS_REGION");
        if (region == null) {
            region = "us-east-1";
        }
        
        client = DynamoDbClient.builder()
                .region(Region.of(region))
                .build();
    }
    
    public static DynamoDbClient getClient() {
        return client;
    }
    
    public static String getTableName() {
        String tableName = System.getenv("DYNAMODB_TABLE_NAME");
        return tableName != null ? tableName : "FlightPrices";
    }
}
