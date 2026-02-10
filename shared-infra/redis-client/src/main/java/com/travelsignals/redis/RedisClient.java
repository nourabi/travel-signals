package com.travelsignals.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

public class RedisClient {
    private static JedisPool pool;

    static {
        String host = System.getenv("REDIS_HOST");
        String port = System.getenv("REDIS_PORT");
        
        if (host == null) {
            host = "localhost";
        }
        if (port == null) {
            port = "6379";
        }
        
        pool = new JedisPool(host, Integer.parseInt(port));
    }

    public static Jedis getResource() {
        return pool.getResource();
    }
    
    public static void close() {
        if (pool != null) {
            pool.close();
        }
    }
}
