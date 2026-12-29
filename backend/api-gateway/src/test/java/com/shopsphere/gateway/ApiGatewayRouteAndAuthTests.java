package com.shopsphere.gateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopsphere.gateway.filter.JwtAuthenticationGlobalFilter;
import com.shopsphere.gateway.security.JwtUtil;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.context.TestPropertySource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
        "eureka.client.enabled=false",
        "jwt.secret=TestSecretKeyForShopSphereGatewayMustBeAtLeast32Bytes"
})
class ApiGatewayRouteAndAuthTests {

    private static final String TEST_SECRET = "TestSecretKeyForShopSphereGatewayMustBeAtLeast32Bytes";

    @Autowired
    private RouteDefinitionLocator routeDefinitionLocator;

    @Test
    void gatewayDefinesAllExpectedRoutes() {
        List<String> routeIds = routeDefinitionLocator.getRouteDefinitions()
                .map(def -> def.getId())
                .collectList()
                .block();

        assertNotNull(routeIds);
        assertTrue(routeIds.contains("product-service"));
        assertTrue(routeIds.contains("user-service"));
        assertTrue(routeIds.contains("auth-service"));
        assertTrue(routeIds.contains("order-service"));
        assertTrue(routeIds.contains("payment-service"));
    }

    @Test
    void publicEndpointsArePermittedWithoutToken() {
        JwtAuthenticationGlobalFilter filter = new JwtAuthenticationGlobalFilter(
                new JwtUtil(TEST_SECRET), new ObjectMapper());

        assertTrue(filter.isPublicEndpoint(HttpMethod.GET, "/api/products"));
        assertTrue(filter.isPublicEndpoint(HttpMethod.GET, "/api/products/1"));
        assertTrue(filter.isPublicEndpoint(HttpMethod.POST, "/api/auth/login"));
        assertTrue(filter.isPublicEndpoint(HttpMethod.POST, "/api/auth/register"));
        assertTrue(filter.isPublicEndpoint(HttpMethod.GET, "/actuator/health"));

        assertFalse(filter.isPublicEndpoint(HttpMethod.POST, "/api/products"));
        assertFalse(filter.isPublicEndpoint(HttpMethod.GET, "/api/orders"));
        assertFalse(filter.isPublicEndpoint(HttpMethod.GET, "/api/users"));
        assertFalse(filter.isPublicEndpoint(HttpMethod.POST, "/api/payments/initiate"));
    }

    @Test
    void protectedEndpointRejectsMissingTokenWith401() {
        JwtAuthenticationGlobalFilter filter = new JwtAuthenticationGlobalFilter(
                new JwtUtil(TEST_SECRET), new ObjectMapper());

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/orders").build());

        StepVerifier.create(filter.filter(exchange, ex -> Mono.empty()))
                .verifyComplete();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void protectedEndpointAcceptsValidJwtAndInjectsHeaders() {
        JwtAuthenticationGlobalFilter filter = new JwtAuthenticationGlobalFilter(
                new JwtUtil(TEST_SECRET), new ObjectMapper());

        SecretKey key = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject("alice@example.com")
                .claim("userId", 42L)
                .claim("role", "CUSTOMER")
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(3600)))
                .signWith(key)
                .compact();

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .build());

        String[] forwardedRole = new String[1];
        String[] forwardedUserId = new String[1];

        StepVerifier.create(filter.filter(exchange, ex -> {
            forwardedRole[0] = ex.getRequest().getHeaders().getFirst("X-User-Role");
            forwardedUserId[0] = ex.getRequest().getHeaders().getFirst("X-User-Id");
            return Mono.empty();
        })).verifyComplete();

        assertEquals("CUSTOMER", forwardedRole[0]);
        assertEquals("42", forwardedUserId[0]);
    }
}
