package com.shopsphere.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Entry point for the ShopSphere Eureka Discovery Server.
 *
 * Think of Eureka as the "phone book" of our microservices architecture:
 * every service registers itself here, and other services look it up by name
 * (e.g., PRODUCT-SERVICE) instead of hardcoding IP addresses and ports.
 */
@SpringBootApplication
@EnableEurekaServer
public class DiscoveryServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServerApplication.class, args);
    }
}
