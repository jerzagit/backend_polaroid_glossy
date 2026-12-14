package com.polaroid.repository;

import com.polaroid.model.Order;
import com.polaroid.model.enums.OrderStatus;
import com.polaroid.model.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID>, JpaSpecificationExecutor<Order> {
    Optional<Order> findByOrderNumber(String orderNumber);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.orderNumber = :orderNumber")
    Optional<Order> lockByOrderNumber(@Param("orderNumber") String orderNumber);
    Optional<Order> findByUserIdAndCheckoutKey(UUID userId, String checkoutKey);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> lockById(@Param("id") UUID id);
    Optional<Order> findByToyyibpayRef(String toyyibpayRef);
    
    Page<Order> findByUserId(UUID userId, Pageable pageable);
    Page<Order> findByUserIdAndStatus(UUID userId, OrderStatus status, Pageable pageable);
    Page<Order> findByAffiliateId(UUID affiliateId, Pageable pageable);
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);
    Page<Order> findByPaymentStatus(PaymentStatus paymentStatus, Pageable pageable);
    long countByUserId(UUID userId);
    long countByUserIdAndStatus(UUID userId, OrderStatus status);
    List<Order> findByStatusAndExpiresAtBefore(OrderStatus status, LocalDateTime expiresAt);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.filesDeletedAt IS NULL " +
           "AND o.filesDeleteAfter IS NOT NULL " +
           "AND o.filesDeleteAfter <= :now " +
           "AND o.status IN :statuses " +
           "ORDER BY o.filesDeleteAfter ASC")
    List<Order> findDueForFileDeletion(
            @Param("now") LocalDateTime now,
            @Param("statuses") List<OrderStatus> statuses,
            Pageable pageable);
    
    @Query("SELECT o FROM Order o WHERE " +
           "(:status IS NULL OR o.status = :status) AND " +
           "(:paymentStatus IS NULL OR o.paymentStatus = :paymentStatus) AND " +
           "(:customerState IS NULL OR o.customerState = :customerState) AND " +
           "(o.createdAt >= :fromDate) AND " +
           "(o.createdAt <= :toDate)")
    Page<Order> findWithFilters(
            @Param("status") OrderStatus status,
            @Param("paymentStatus") PaymentStatus paymentStatus,
            @Param("customerState") String customerState,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable
    );
    
    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = :status")
    long countByStatus(@Param("status") OrderStatus status);
    
    @Query("SELECT COUNT(o) FROM Order o WHERE o.paymentStatus = :paymentStatus")
    long countByPaymentStatus(@Param("paymentStatus") PaymentStatus paymentStatus);
    
    @Query("SELECT SUM(o.total) FROM Order o WHERE o.paymentStatus = :paymentStatus AND o.createdAt BETWEEN :from AND :to")
    BigDecimal sumTotalByPaymentStatusAndDateRange(
            @Param("paymentStatus") PaymentStatus paymentStatus,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );
    
    @Query("SELECT o.customerState, COUNT(o) FROM Order o GROUP BY o.customerState")
    List<Object[]> countByState();
    
    @Query("SELECT o.status, COUNT(o) FROM Order o GROUP BY o.status")
    List<Object[]> countByStatusGrouped();
    
    @Query("SELECT FUNCTION('DATE', o.createdAt), COUNT(o), SUM(o.total) FROM Order o " +
           "WHERE o.createdAt BETWEEN :from AND :to GROUP BY FUNCTION('DATE', o.createdAt)")
    List<Object[]> getDailySales(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
    
    long countByAffiliateId(UUID affiliateId);
    
    List<Order> findByPaymentStatusAndPaidAtBetween(PaymentStatus paymentStatus, LocalDateTime from, LocalDateTime to);

    List<Order> findByPaymentStatusAndCreatedAtBefore(PaymentStatus paymentStatus, LocalDateTime createdAt);

    List<Order> findByPaymentStatusInAndCreatedAtBefore(List<PaymentStatus> paymentStatuses, LocalDateTime createdAt);

    @Query("SELECT o FROM Order o WHERE o.paymentProofUrl IS NOT NULL")
    List<Order> findWithPaymentProof();

    @Query("SELECT o FROM Order o WHERE o.paymentProofUrl IS NOT NULL AND o.paymentStatus = :paymentStatus")
    Page<Order> findWithPaymentProofAndPaymentStatus(@Param("paymentStatus") PaymentStatus paymentStatus, Pageable pageable);
}
