package com.shopsphere.product.service.impl;

import com.shopsphere.product.dto.*;
import com.shopsphere.product.entity.Product;
import com.shopsphere.product.exception.BadRequestException;
import com.shopsphere.product.exception.InsufficientStockException;
import com.shopsphere.product.exception.ResourceNotFoundException;
import com.shopsphere.product.repository.ProductRepository;
import com.shopsphere.product.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductServiceImpl.class);
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "name", "price", "quantity", "category", "createdAt");

    private final ProductRepository productRepository;

    public ProductServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        validatePriceAndStock(request.getPrice(), request.getQuantity());

        Product product = new Product();
        mapRequestToEntity(request, product);
        Product saved = productRepository.save(product);

        log.info("Created product id={} name='{}' price={}", saved.getId(), saved.getName(), saved.getPrice());
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> getAllProducts(
            String search,
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            boolean includeInactive,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("minPrice cannot be negative.");
        }
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("maxPrice cannot be negative.");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("minPrice cannot be greater than maxPrice.");
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String safeSortField = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortField));

        String cleanSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        String cleanCategory = (category != null && !category.isBlank()) ? category.trim() : null;

        Page<Product> productPage = productRepository.searchProducts(
                cleanSearch, cleanCategory, minPrice, maxPrice, includeInactive, pageable
        );

        List<ProductResponse> content = productPage.getContent().stream()
                .map(this::mapToResponse)
                .toList();

        return new PagedResponse<>(
                content,
                productPage.getNumber(),
                productPage.getSize(),
                productPage.getTotalElements(),
                productPage.getTotalPages(),
                productPage.isFirst(),
                productPage.isLast()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = findProductOrThrow(id);
        return mapToResponse(product);
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        validatePriceAndStock(request.getPrice(), request.getQuantity());

        Product product = findProductOrThrow(id);
        mapRequestToEntity(request, product);
        Product updated = productRepository.save(product);

        log.info("Updated product id={} name='{}'", updated.getId(), updated.getName());
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {
        Product product = findProductOrThrow(id);
        productRepository.delete(product);
        log.info("Deleted product id={}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getCategories() {
        return productRepository.findActiveCategories();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getLowStockProducts(int threshold) {
        int safeThreshold = Math.max(threshold, 0);
        return productRepository.findByActiveTrueAndQuantityLessThanEqualOrderByQuantityAsc(safeThreshold)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StockCheckResponse checkStock(Long id, int requestedQuantity) {
        if (requestedQuantity <= 0) {
            throw new BadRequestException("Requested quantity must be greater than zero.");
        }
        Product product = findProductOrThrow(id);
        boolean available = Boolean.TRUE.equals(product.getActive()) && product.getQuantity() >= requestedQuantity;
        return new StockCheckResponse(
                product.getId(),
                product.getName(),
                requestedQuantity,
                product.getQuantity(),
                product.getActive(),
                available
        );
    }

    @Override
    @Transactional
    public ProductResponse updateInventory(Long id, int newQuantity) {
        if (newQuantity < 0) {
            throw new BadRequestException("Stock quantity cannot be negative.");
        }
        Product product = findProductOrThrow(id);
        product.setQuantity(newQuantity);
        Product saved = productRepository.save(product);
        log.info("Set inventory for product id={} to {}", id, newQuantity);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public ProductResponse reduceStock(Long id, int quantity) {
        if (quantity <= 0) {
            throw new BadRequestException("Reduction quantity must be greater than zero.");
        }
        Product existing = findProductOrThrow(id);
        if (!Boolean.TRUE.equals(existing.getActive())) {
            throw new InsufficientStockException("Product '" + existing.getName() + "' is currently unavailable.");
        }

        int updatedRows = productRepository.reduceStockAtomically(id, quantity);
        if (updatedRows == 0) {
            throw new InsufficientStockException(
                    "Insufficient stock for product '" + existing.getName() + "'. Available: "
                            + existing.getQuantity() + ", requested: " + quantity);
        }

        Product refreshed = findProductOrThrow(id);
        log.info("Reduced stock for product id={} by {} (remaining={})", id, quantity, refreshed.getQuantity());
        return mapToResponse(refreshed);
    }

    @Override
    @Transactional
    public ProductResponse restoreStock(Long id, int quantity) {
        if (quantity <= 0) {
            throw new BadRequestException("Restore quantity must be greater than zero.");
        }
        findProductOrThrow(id);
        productRepository.restoreStockAtomically(id, quantity);
        Product refreshed = findProductOrThrow(id);
        log.info("Restored stock for product id={} by {} (newQuantity={})", id, quantity, refreshed.getQuantity());
        return mapToResponse(refreshed);
    }

    @Override
    @Transactional
    public ProductResponse setProductActiveStatus(Long id, boolean active) {
        Product product = findProductOrThrow(id);
        product.setActive(active);
        Product saved = productRepository.save(product);
        log.info("Set active status for product id={} to {}", id, active);
        return mapToResponse(saved);
    }

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private void validatePriceAndStock(BigDecimal price, Integer quantity) {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Product price must be greater than zero.");
        }
        if (quantity == null || quantity < 0) {
            throw new BadRequestException("Product stock quantity cannot be negative.");
        }
    }

    private void mapRequestToEntity(ProductRequest request, Product product) {
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        product.setCategory(request.getCategory().trim());
        product.setBrand(request.getBrand() != null ? request.getBrand().trim() : null);
        product.setPrice(request.getPrice());
        product.setQuantity(request.getQuantity());
        product.setImageUrl(request.getImageUrl() != null && !request.getImageUrl().isBlank()
                ? request.getImageUrl().trim()
                : null);
        product.setActive(request.getActive() != null ? request.getActive() : true);
    }

    private ProductResponse mapToResponse(Product product) {
        ProductResponse res = new ProductResponse();
        res.setId(product.getId());
        res.setName(product.getName());
        res.setDescription(product.getDescription());
        res.setCategory(product.getCategory());
        res.setBrand(product.getBrand());
        res.setPrice(product.getPrice());
        res.setQuantity(product.getQuantity());
        res.setImageUrl(product.getImageUrl());
        res.setActive(product.getActive());
        res.setInStock(Boolean.TRUE.equals(product.getActive()) && product.getQuantity() > 0);
        res.setCreatedAt(product.getCreatedAt());
        res.setUpdatedAt(product.getUpdatedAt());
        return res;
    }
}
