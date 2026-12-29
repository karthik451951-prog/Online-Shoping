package com.shopsphere.product.service;

import com.shopsphere.product.dto.*;

import java.math.BigDecimal;
import java.util.List;

public interface ProductService {

    ProductResponse createProduct(ProductRequest request);

    PagedResponse<ProductResponse> getAllProducts(
            String search,
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            boolean includeInactive,
            int page,
            int size,
            String sortBy,
            String sortDir
    );

    ProductResponse getProductById(Long id);

    ProductResponse updateProduct(Long id, ProductRequest request);

    void deleteProduct(Long id);

    List<String> getCategories();

    List<ProductResponse> getLowStockProducts(int threshold);

    StockCheckResponse checkStock(Long id, int requestedQuantity);

    ProductResponse updateInventory(Long id, int newQuantity);

    ProductResponse reduceStock(Long id, int quantity);

    ProductResponse restoreStock(Long id, int quantity);

    ProductResponse setProductActiveStatus(Long id, boolean active);
}
