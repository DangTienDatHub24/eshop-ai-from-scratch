package com.dangtiendat.eshop.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @EntityGraph(attributePaths = "category")
    java.util.List<Product> findByActiveTrueOrderByIdAsc(Pageable pageable);
    boolean existsByCategoryId(Long categoryId);
    long countByActiveTrue();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findLocked(@Param("id") Long id);
    @EntityGraph(attributePaths = "category")
    @Query("""
        SELECT p FROM Product p
        WHERE p.active = true
          AND (:category IS NULL OR p.category.id = :category)
          AND LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
        """)
    Page<Product> search(@Param("q") String query, @Param("category") Long category, Pageable pageable);
}
