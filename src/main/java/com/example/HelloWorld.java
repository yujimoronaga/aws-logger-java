package com.example;

import com.example.logger.AwsLogger;

public class HelloWorld {
    public static void main(String[] args) {
        AwsLogger logger = new AwsLogger("my-redis-cluster", "my-cluster.cache.amazonaws.com");
        logger.init();
        logger.log("Hello World");
        logger.close();
    }
}