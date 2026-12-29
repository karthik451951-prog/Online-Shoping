package com.shopsphere.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Entry point for the ShopSphere API Gateway.
 *
 * All frontend and external client requests pass through this single door (port 8080).
 * It handles routing via Eureka service discovery, CORS, JWT validation, correlation IDs,
 * request logging, and centralized error responses.
 */
@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
