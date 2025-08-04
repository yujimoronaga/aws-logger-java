package com.example.logger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import software.amazon.awssdk.services.elasticache.ElastiCacheClient;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AwsLoggerLocalTest {

    @Mock
    private JedisPool mockJedisPool;

    @Mock
    private Jedis mockJedis;

    @Mock
    private ElastiCacheClient mockElastiCacheClient;

    private AwsLogger awsLogger;
    private ByteArrayOutputStream outputStream;
    private PrintStream originalOut;

    @BeforeEach
    void setUp() {
        awsLogger = new AwsLogger("test-cluster", "test-endpoint");
        
        // Capture System.out for testing
        outputStream = new ByteArrayOutputStream();
        originalOut = System.out;
        System.setOut(new PrintStream(outputStream));
    }

    @Test
    void testConstructor() {
        assertNotNull(awsLogger);
    }

    @Test
    void testInitialization() {
        // Mock static ElastiCacheClient.builder()
        try (MockedStatic<ElastiCacheClient> mockedStatic = mockStatic(ElastiCacheClient.class)) {
            ElastiCacheClient.Builder mockBuilder = mock(ElastiCacheClient.Builder.class);
            mockedStatic.when(ElastiCacheClient::builder).thenReturn(mockBuilder);
            when(mockBuilder.region(any())).thenReturn(mockBuilder);
            when(mockBuilder.credentialsProvider(any())).thenReturn(mockBuilder);
            when(mockBuilder.build()).thenReturn(mockElastiCacheClient);

            // Mock JedisPool constructor
            try (MockedStatic<JedisPool> jedisPoolMock = mockStatic(JedisPool.class)) {
                jedisPoolMock.when(() -> new JedisPool(any(), anyString(), anyInt()))
                        .thenReturn(mockJedisPool);
                when(mockJedisPool.getResource()).thenReturn(mockJedis);
                when(mockJedis.ping()).thenReturn("PONG");

                awsLogger.init();

                String output = outputStream.toString();
                assertTrue(output.contains("Initializing AWS Logger..."));
                assertTrue(output.contains("Connecting to AWS ElastiCache..."));
                assertTrue(output.contains("AWS ElastiCache connection established"));
                assertTrue(output.contains("AWS Logger initialization complete"));
            }
        }
    }

    @Test
    void testLogWithoutInitialization() {
        ByteArrayOutputStream errorStream = new ByteArrayOutputStream();
        PrintStream originalErr = System.err;
        System.setErr(new PrintStream(errorStream));

        awsLogger.log("Test message");

        String errorOutput = errorStream.toString();
        assertTrue(errorOutput.contains("Logger not initialized. Call init() first."));

        System.setErr(originalErr);
    }

    @Test
    void testLogWithInitialization() {
        // Mock initialization
        try (MockedStatic<ElastiCacheClient> mockedStatic = mockStatic(ElastiCacheClient.class)) {
            ElastiCacheClient.Builder mockBuilder = mock(ElastiCacheClient.Builder.class);
            mockedStatic.when(ElastiCacheClient::builder).thenReturn(mockBuilder);
            when(mockBuilder.region(any())).thenReturn(mockBuilder);
            when(mockBuilder.credentialsProvider(any())).thenReturn(mockBuilder);
            when(mockBuilder.build()).thenReturn(mockElastiCacheClient);

            try (MockedStatic<JedisPool> jedisPoolMock = mockStatic(JedisPool.class)) {
                jedisPoolMock.when(() -> new JedisPool(any(), anyString(), anyInt()))
                        .thenReturn(mockJedisPool);
                when(mockJedisPool.getResource()).thenReturn(mockJedis);
                when(mockJedis.ping()).thenReturn("PONG");

                awsLogger.init();
                awsLogger.log("Hello World");

                String output = outputStream.toString();
                assertTrue(output.contains("Hello World"));
                assertTrue(output.contains("Log sent to Redis ElastiCache"));

                verify(mockJedis).lpush(eq("app-logs"), contains("Hello World"));
                verify(mockJedis).ltrim("app-logs", 0, 999);
            }
        }
    }

    @Test
    void testDoubleInitialization() {
        try (MockedStatic<ElastiCacheClient> mockedStatic = mockStatic(ElastiCacheClient.class)) {
            ElastiCacheClient.Builder mockBuilder = mock(ElastiCacheClient.Builder.class);
            mockedStatic.when(ElastiCacheClient::builder).thenReturn(mockBuilder);
            when(mockBuilder.region(any())).thenReturn(mockBuilder);
            when(mockBuilder.credentialsProvider(any())).thenReturn(mockBuilder);
            when(mockBuilder.build()).thenReturn(mockElastiCacheClient);

            try (MockedStatic<JedisPool> jedisPoolMock = mockStatic(JedisPool.class)) {
                jedisPoolMock.when(() -> new JedisPool(any(), anyString(), anyInt()))
                        .thenReturn(mockJedisPool);
                when(mockJedisPool.getResource()).thenReturn(mockJedis);
                when(mockJedis.ping()).thenReturn("PONG");

                awsLogger.init();
                awsLogger.init(); // Second call

                String output = outputStream.toString();
                assertTrue(output.contains("Logger already initialized"));
            }
        }
    }

    @Test
    void testClose() {
        try (MockedStatic<ElastiCacheClient> mockedStatic = mockStatic(ElastiCacheClient.class)) {
            ElastiCacheClient.Builder mockBuilder = mock(ElastiCacheClient.Builder.class);
            mockedStatic.when(ElastiCacheClient::builder).thenReturn(mockBuilder);
            when(mockBuilder.region(any())).thenReturn(mockBuilder);
            when(mockBuilder.credentialsProvider(any())).thenReturn(mockBuilder);
            when(mockBuilder.build()).thenReturn(mockElastiCacheClient);

            try (MockedStatic<JedisPool> jedisPoolMock = mockStatic(JedisPool.class)) {
                jedisPoolMock.when(() -> new JedisPool(any(), anyString(), anyInt()))
                        .thenReturn(mockJedisPool);
                when(mockJedisPool.getResource()).thenReturn(mockJedis);
                when(mockJedis.ping()).thenReturn("PONG");

                awsLogger.init();
                awsLogger.close();

                verify(mockJedisPool).close();
                verify(mockElastiCacheClient).close();
            }
        }
    }

    void tearDown() {
        System.setOut(originalOut);
    }
}