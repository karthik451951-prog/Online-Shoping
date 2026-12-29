package com.shopsphere.product.controller;

import com.shopsphere.product.dto.*;
import com.shopsphere.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Product catalogue and inventory management endpoints")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    @Operation(summary = "Add a new product (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Product created successfully.", created));
    }

    @GetMapping
    @Operation(summary = "Browse, search, filter, sort, and paginate products")
    public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> getAllProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        PagedResponse<ProductResponse> products = productService.getAllProducts(
                search, category, minPrice, maxPrice, includeInactive, page, size, sortBy, sortDir
        );
        return ResponseEntity.ok(ApiResponse.ok("Products retrieved successfully.", products));
    }

    @GetMapping("/categories")
    @Operation(summary = "List all active product categories")
    public ResponseEntity<ApiResponse<List<String>>> getCategories() {
        return ResponseEntity.ok(ApiResponse.ok("Categories retrieved successfully.", productService.getCategories()));
    }

    @GetMapping("/low-stock")
    @Operation(summary = "Get active products at or below stock threshold (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getLowStockProducts(
            @RequestParam(defaultValue = "10") int threshold
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Low-stock products retrieved.", productService.getLowStockProducts(threshold)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product details by ID")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Product retrieved successfully.", productService.getProductById(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing product (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Product updated successfully.", productService.updateProduct(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a product by ID (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.ok("Product deleted successfully.", null));
    }

    @GetMapping("/{id}/stock")
    @Operation(summary = "Check whether requested quantity is available in stock")
    public ResponseEntity<ApiResponse<StockCheckResponse>> checkStock(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int quantity
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Stock availability checked.", productService.checkStock(id, quantity)));
    }

    @PutMapping("/{id}/inventory")
    @Operation(summary = "Set exact inventory stock quantity (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ProductResponse>> updateInventory(
            @PathVariable Long id,
            @Valid @RequestBody InventoryUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Inventory updated successfully.",
                productService.updateInventory(id, request.getQuantity())));
    }

    @PutMapping("/{id}/inventory/reduce")
    @Operation(summary = "Atomically reduce stock quantity (Order Service / ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ProductResponse>> reduceStock(
            @PathVariable Long id,
            @RequestParam int quantity
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Stock reduced successfully.",
                productService.reduceStock(id, quantity)));
    }

    @PutMapping("/{id}/inventory/restore")
    @Operation(summary = "Restore stock quantity on cancellation/compensation (Order Service / ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ProductResponse>> restoreStock(
            @PathVariable Long id,
            @RequestParam int quantity
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Stock restored successfully.",
                productService.restoreStock(id, quantity)));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a product (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ProductResponse>> setActiveStatus(
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        String message = active ? "Product activated successfully." : "Product deactivated successfully.";
        return ResponseEntity.ok(ApiResponse.ok(message, productService.setProductActiveStatus(id, active)));
    }
}
