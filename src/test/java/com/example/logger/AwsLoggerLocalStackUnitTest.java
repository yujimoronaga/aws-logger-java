package com.example.logger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.containers.localstack.LocalStackContainer.Service;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import redis.clients.jedis.Jedis;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.elasticache.ElastiCacheClient;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class AwsLoggerLocalStackUnitTest {

    @Container
    static LocalStackContainer localstack = new LocalStackContainer(DockerImageName.parse("localstack/localstack:2.3"))
            .withServices(Service.ELASTICACHE);

    @Container
    static org.testcontainers.containers.GenericContainer<?> redis = new org.testcontainers.containers.GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);

    private AwsLogger awsLogger;
    private ByteArrayOutputStream outputStream;
    private PrintStream originalOut;
    private ElastiCacheClient elastiCacheClient;

    @BeforeEach
    void setUp() {
        // Setup ElastiCache client pointing to LocalStack
        elastiCacheClient = ElastiCacheClient.builder()
                .endpointOverride(localstack.getEndpointOverride(Service.ELASTICACHE))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(localstack.getAccessKey(), localstack.getSecretKey())
                ))
                .region(Region.US_EAST_1)
                .build();

        // Get Redis container endpoint
        String redisEndpoint = redis.getHost();
        Integer redisPort = redis.getMappedPort(6379);

        // Create logger with Redis container endpoint
        awsLogger = new TestableAwsLogger("test-cluster", redisEndpoint + ":" + redisPort, elastiCacheClient);

        // Capture System.out for testing
        outputStream = new ByteArrayOutputStream();
        originalOut = System.out;
        System.setOut(new PrintStream(outputStream));
    }

    @AfterEach
    void tearDown() {
        if (awsLogger != null) {
            awsLogger.close();
        }
        if (elastiCacheClient != null) {
            elastiCacheClient.close();
        }
        System.setOut(originalOut);
    }

    @Test
    void testInitializationWithLocalStackMock() {
        awsLogger.init();

        String output = outputStream.toString();
        assertTrue(output.contains("Initializing AWS Logger..."));
        assertTrue(output.contains("AWS ElastiCache connection established"));
        assertTrue(output.contains("AWS Logger initialization complete"));
    }

    @Test
    void testLogToMockedRedisContainer() throws InterruptedException {
        awsLogger.init();
        
        // Wait for initialization to complete
        Thread.sleep(1000);
        
        awsLogger.log("Integration Test Message");

        String output = outputStream.toString();
        assertTrue(output.contains("Integration Test Message"));
        assertTrue(output.contains("Log sent to Redis ElastiCache"));

        // Verify log was actually stored in mocked Redis container
        try (Jedis jedis = new Jedis(redis.getHost(), redis.getMappedPort(6379))) {
            java.util.List<String> logs = jedis.lrange("app-logs", 0, -1);
            assertFalse(logs.isEmpty());
            assertTrue(logs.get(0).contains("Integration Test Message"));
        }
    }

    @Test
    void testMultipleLogsWithRedisContainer() throws InterruptedException {
        awsLogger.init();
        Thread.sleep(1000);

        awsLogger.log("Message 1");
        awsLogger.log("Message 2");
        awsLogger.log("Message 3");

        // Verify all logs were stored in mocked Redis container
        try (Jedis jedis = new Jedis(redis.getHost(), redis.getMappedPort(6379))) {
            java.util.List<String> logs = jedis.lrange("app-logs", 0, -1);
            assertEquals(3, logs.size());
            assertTrue(logs.get(0).contains("Message 3")); // Latest first (LPUSH)
            assertTrue(logs.get(1).contains("Message 2"));
            assertTrue(logs.get(2).contains("Message 1"));
        }
    }

    @Test
    void testRedisConnectionFailure() {
        // Create logger with invalid endpoint
        AwsLogger failLogger = new TestableAwsLogger("test-cluster", "invalid-endpoint:6379", elastiCacheClient);
        
        ByteArrayOutputStream errorStream = new ByteArrayOutputStream();
        PrintStream originalErr = System.err;
        System.setErr(new PrintStream(errorStream));

        failLogger.init();
        failLogger.log("Test message");

        String output = outputStream.toString();
        assertTrue(output.contains("Using localhost Redis for development"));

        System.setErr(originalErr);
        failLogger.close();
    }

    // Custom testable version of AwsLogger that allows injection of ElastiCache client
    private static class TestableAwsLogger extends AwsLogger {
        private final ElastiCacheClient injectedClient;

        public TestableAwsLogger(String clusterName, String redisEndpoint, ElastiCacheClient client) {
            super(clusterName, redisEndpoint);
            this.injectedClient = client;
        }

        @Override
        public void init() {
            if (isInitialized()) {
                System.out.println("Logger already initialized");
                return;
            }

            System.out.println("Initializing AWS Logger...");
            System.out.println("Connecting to AWS ElastiCache...");

            // Use injected client instead of creating new one
            setElastiCacheClient(injectedClient);

            System.out.println("AWS ElastiCache connection established");
            System.out.println("Connecting to Redis cluster: " + getClusterName());

            initializeRedisConnection();
            setInitialized(true);
            System.out.println("AWS Logger initialization complete");
        }
    }
}