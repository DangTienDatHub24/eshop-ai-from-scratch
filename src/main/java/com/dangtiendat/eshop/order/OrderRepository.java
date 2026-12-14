package com.dangtiendat.eshop.order;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.math.BigDecimal;

public interface OrderRepository extends JpaRepository<ShopOrder, Long> {
    long countByStatus(OrderStatus status);
    @Query("SELECT COALESCE(SUM(o.total), 0) FROM ShopOrder o WHERE o.status = com.dangtiendat.eshop.order.OrderStatus.COMPLETED")
    BigDecimal completedRevenue();
    Optional<ShopOrder> findByCustomerIdAndRequestKey(Long customerId, String requestKey);
    Page<ShopOrder> findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(String email, Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM ShopOrder o WHERE o.id = :id")
    Optional<ShopOrder> findLocked(@Param("id") Long id);
}
