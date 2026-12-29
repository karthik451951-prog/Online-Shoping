package com.shopsphere.product;

import com.shopsphere.product.dto.PagedResponse;
import com.shopsphere.product.dto.ProductRequest;
import com.shopsphere.product.dto.ProductResponse;
import com.shopsphere.product.entity.Product;
import com.shopsphere.product.exception.BadRequestException;
import com.shopsphere.product.exception.InsufficientStockException;
import com.shopsphere.product.exception.ResourceNotFoundException;
import com.shopsphere.product.repository.ProductRepository;
import com.shopsphere.product.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private Product sampleProduct;
    private ProductRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleProduct = new Product(
                "Wireless Headphones", "ANC over-ear", "Electronics", "SoundCraft",
                new BigDecimal("4999.00"), 10, "https://example.com/hp.jpg", true
        );
        sampleProduct.setId(1L);

        sampleRequest = new ProductRequest();
        sampleRequest.setName("Wireless Headphones");
        sampleRequest.setDescription("ANC over-ear");
        sampleRequest.setCategory("Electronics");
        sampleRequest.setBrand("SoundCraft");
        sampleRequest.setPrice(new BigDecimal("4999.00"));
        sampleRequest.setQuantity(10);
        sampleRequest.setActive(true);
    }

    @Test
    void createProductSuccess() {
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        ProductResponse response = productService.createProduct(sampleRequest);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Wireless Headphones", response.getName());
        assertEquals(new BigDecimal("4999.00"), response.getPrice());
        assertTrue(response.getInStock());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void createProductRejectsNegativePrice() {
        sampleRequest.setPrice(new BigDecimal("-100.00"));
        assertThrows(BadRequestException.class, () -> productService.createProduct(sampleRequest));
        verify(productRepository, never()).save(any());
    }

    @Test
    void createProductRejectsNegativeStock() {
        sampleRequest.setQuantity(-5);
        assertThrows(BadRequestException.class, () -> productService.createProduct(sampleRequest));
        verify(productRepository, never()).save(any());
    }

    @Test
    void getAllProductsReturnsPagedResult() {
        Page<Product> page = new PageImpl<>(List.of(sampleProduct));
        when(productRepository.searchProducts(any(), any(), any(), any(), anyBoolean(), any(Pageable.class)))
                .thenReturn(page);

        PagedResponse<ProductResponse> result = productService.getAllProducts(
                "Wireless", "Electronics", null, null, false, 0, 10, "price", "asc");

        assertEquals(1, result.getContent().size());
        assertEquals(1L, result.getTotalElements());
    }

    @Test
    void getProductByIdThrowsWhenMissing() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> productService.getProductById(99L));
    }

    @Test
    void updateProductSuccess() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        sampleRequest.setName("Updated Headphones");
        ProductResponse updated = productService.updateProduct(1L, sampleRequest);

        assertEquals("Updated Headphones", updated.getName());
        verify(productRepository).save(sampleProduct);
    }

    @Test
    void deleteProductSuccess() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        productService.deleteProduct(1L);
        verify(productRepository).delete(sampleProduct);
    }

    @Test
    void reduceStockThrowsWhenInsufficient() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.reduceStockAtomically(1L, 25)).thenReturn(0);

        assertThrows(InsufficientStockException.class, () -> productService.reduceStock(1L, 25));
    }
}
