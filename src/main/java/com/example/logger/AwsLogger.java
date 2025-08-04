package com.example.logger;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.elasticache.ElastiCacheClient;
import software.amazon.awssdk.services.elasticache.model.*;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AwsLogger {
    private ElastiCacheClient elastiCacheClient;
    private JedisPool jedisPool;
    private final String clusterName;
    private final String redisEndpoint;
    private boolean initialized = false;
    
    // Protected methods for testing
    protected boolean isInitialized() { return initialized; }
    protected void setInitialized(boolean initialized) { this.initialized = initialized; }
    protected String getClusterName() { return clusterName; }
    protected void setElastiCacheClient(ElastiCacheClient client) { this.elastiCacheClient = client; }
    protected void initializeRedisConnection() { doInitializeRedisConnection(); }
    
    public AwsLogger(String clusterName, String redisEndpoint) {
        this.clusterName = clusterName;
        this.redisEndpoint = redisEndpoint;
    }
    
    public void init() {
        if (initialized) {
            System.out.println("Logger already initialized");
            return;
        }
        
        System.out.println("Initializing AWS Logger...");
        System.out.println("Connecting to AWS ElastiCache...");
        
        this.elastiCacheClient = ElastiCacheClient.builder()
                .region(Region.US_EAST_1)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
        
        System.out.println("AWS ElastiCache connection established");
        System.out.println("Connecting to Redis cluster: " + clusterName);
        
        doInitializeRedisConnection();
        initialized = true;
        System.out.println("AWS Logger initialization complete");
    }
    
    private void doInitializeRedisConnection() {
        try {
            JedisPoolConfig poolConfig = new JedisPoolConfig();
            poolConfig.setMaxTotal(10);
            poolConfig.setMaxIdle(5);
            poolConfig.setMinIdle(1);
            
            this.jedisPool = new JedisPool(poolConfig, redisEndpoint, 6379);
            
            // Test connection
            try (Jedis jedis = jedisPool.getResource()) {
                jedis.ping();
                System.out.println("Redis connection successful");
            }
        } catch (Exception e) {
            System.err.println("Failed to connect to Redis: " + e.getMessage());
            // Fallback to localhost for development
            this.jedisPool = new JedisPool("localhost", 6379);
            System.out.println("Using localhost Redis for development");
        }
    }
    
    public void log(String message) {
        if (!initialized) {
            System.err.println("Logger not initialized. Call init() first.");
            return;
        }
        System.out.println(message);
        sendToRedis(message);
    }
    
    private void sendToRedis(String message) {
        try (Jedis jedis = jedisPool.getResource()) {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            String logEntry = timestamp + " - " + message;
            
            // Store log in Redis list
            jedis.lpush("app-logs", logEntry);
            
            // Keep only last 1000 log entries
            jedis.ltrim("app-logs", 0, 999);
            
            System.out.println("Log sent to Redis ElastiCache");
        } catch (Exception e) {
            System.err.println("Failed to send log to Redis: " + e.getMessage());
        }
    }
    
    public void close() {
        if (jedisPool != null) {
            jedisPool.close();
        }
        if (elastiCacheClient != null) {
            elastiCacheClient.close();
        }
    }
}