package com.shopsphere.gateway.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/gateway")
public class GatewayInfoController {

    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> info() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("application", "ShopSphere API Gateway");
        data.put("status", "UP");
        data.put("timestamp", Instant.now().toString());
        data.put("routes", List.of(
                "/api/products/** -> PRODUCT-SERVICE",
                "/api/users/** -> USER-SERVICE",
                "/api/auth/** -> USER-SERVICE",
                "/api/orders/** -> ORDER-SERVICE",
                "/api/payments/** -> PAYMENT-SERVICE"
        ));
        return ResponseEntity.ok(data);
    }
}
