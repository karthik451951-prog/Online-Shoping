package com.shopsphere.product.repository;

import com.shopsphere.product.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Flexible catalog query supporting optional search text, category filter,
     * price range filter, active-only filter, pagination, and sorting.
     */
    @Query("""
            SELECT p FROM Product p
            WHERE (:includeInactive = true OR p.active = true)
              AND (:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(p.description, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(p.brand, '')) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:category IS NULL OR LOWER(p.category) = LOWER(:category))
              AND (:minPrice IS NULL OR p.price >= :minPrice)
              AND (:maxPrice IS NULL OR p.price <= :maxPrice)
            """)
    Page<Product> searchProducts(
            @Param("search") String search,
            @Param("category") String category,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("includeInactive") boolean includeInactive,
            Pageable pageable
    );

    @Query("SELECT DISTINCT p.category FROM Product p WHERE p.active = true ORDER BY p.category ASC")
    List<String> findActiveCategories();

    List<Product> findByActiveTrueAndQuantityLessThanEqualOrderByQuantityAsc(Integer threshold);

    /**
     * Atomic conditional update to safely reduce stock without ever dropping below zero.
     * Returns number of rows updated (1 = success, 0 = insufficient stock or inactive).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Product p SET p.quantity = p.quantity - :qty WHERE p.id = :id AND p.active = true AND p.quantity >= :qty")
    int reduceStockAtomically(@Param("id") Long id, @Param("qty") Integer qty);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Product p SET p.quantity = p.quantity + :qty WHERE p.id = :id")
    int restoreStockAtomically(@Param("id") Long id, @Param("qty") Integer qty);
}
