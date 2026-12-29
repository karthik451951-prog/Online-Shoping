package com.shopsphere.order.client;

import com.shopsphere.order.client.dto.ExternalProductDto;
import com.shopsphere.order.dto.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * OpenFeign declarative HTTP client for PRODUCT-SERVICE discovered via Eureka.
 */
@FeignClient(name = "PRODUCT-SERVICE")
public interface ProductClient {

    @GetMapping("/api/products/{id}")
    ApiResponse<ExternalProductDto> getProductById(@PathVariable("id") Long id);

    @PutMapping("/api/products/{id}/inventory/reduce")
    ApiResponse<ExternalProductDto> reduceStock(@PathVariable("id") Long id, @RequestParam("quantity") int quantity);

    @PutMapping("/api/products/{id}/inventory/restore")
    ApiResponse<ExternalProductDto> restoreStock(@PathVariable("id") Long id, @RequestParam("quantity") int quantity);
}
