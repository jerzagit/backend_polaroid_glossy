package com.polaroid.model;

import com.polaroid.model.base.Auditable;
import com.polaroid.model.enums.OrderStatus;
import com.polaroid.model.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order extends Auditable {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @Column(name = "order_number", unique = true, nullable = false)
    private String orderNumber;
    
    @Column(name = "user_id")
    private UUID userId;
    
    @Column(name = "affiliate_id")
    private UUID affiliateId;
    
    @Column(name = "customer_name", nullable = false)
    private String customerName;
    
    @Column(name = "customer_email", nullable = false)
    private String customerEmail;
    
    @Column(name = "customer_phone")
    private String customerPhone;

    @Column(name = "customer_house_unit_no")
    private String customerHouseUnitNo;

    @Column(name = "customer_address_line_1")
    private String customerAddressLine1;

    @Column(name = "customer_address_line_2")
    private String customerAddressLine2;

    @Column(name = "customer_postcode")
    private String customerPostcode;

    @Column(name = "customer_city")
    private String customerCity;
    
    @Column(name = "customer_state")
    @Builder.Default
    private String customerState = "selangor";

    @Column(name = "customer_country")
    @Builder.Default
    private String customerCountry = "Malaysia";
    
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private OrderStatus status = OrderStatus.PENDING;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status")
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;
    
    @Column(name = "payment_method")
    private String paymentMethod;

    @Column(name = "upload_mode")
    private String uploadMode;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "checkout_key")
    private String checkoutKey;

    @Column(name = "payment_reminder_sent_at")
    private LocalDateTime paymentReminderSentAt;

    /** When the current ToyyibPay bill was issued; restarts the payment window on every re-issue. */
    @Column(name = "payment_link_issued_at")
    private LocalDateTime paymentLinkIssuedAt;

    @Column(name = "upload_reminder_sent_at")
    private LocalDateTime uploadReminderSentAt;

    @Column(name = "payment_proof_url")
    private String paymentProofUrl;

    @Column(name = "payment_reference")
    private String paymentReference;

    @Column(name = "payment_proof_source")
    private String paymentProofSource;
    @Column(name = "payment_review_status")
    private String paymentReviewStatus;
    @Column(name = "payment_verified_by")
    private String paymentVerifiedBy;
    @Column(name = "payment_verified_at")
    private LocalDateTime paymentVerifiedAt;
    @Column(name = "payment_verified_reference", length = 200)
    private String paymentVerifiedReference;
    @Column(name = "payment_amount_received", precision = 10, scale = 2)
    private BigDecimal paymentAmountReceived;
    @Column(name = "payment_review_history", columnDefinition = "TEXT")
    private String paymentReviewHistory;

    @Column(name = "toyyibpay_ref")
    private String toyyibpayRef;
    
    @Column(precision = 10, scale = 2)
    private BigDecimal subtotal;
    
    @Column(precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal shipping = BigDecimal.ZERO;
    
    @Column(precision = 10, scale = 2, nullable = false)
    private BigDecimal total;
    
    @Column(name = "paid_at")
    private LocalDateTime paidAt;
    
    @Column(name = "tracking_number")
    private String trackingNumber;
    
    @Column(name = "shipped_at")
    private LocalDateTime shippedAt;
    
    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;
    
    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;
    
    @Column(name = "cancel_reason")
    private String cancelReason;

    @Column(name = "reopened_at")
    private LocalDateTime reopenedAt;

    @Column(name = "reopened_by")
    private String reopenedBy;

    @Column(name = "reopen_count", nullable = false)
    @Builder.Default
    private Integer reopenCount = 0;

    /** Earliest time the order's R2 objects may be deleted. Null means no pending deletion. */
    @Column(name = "files_delete_after")
    private LocalDateTime filesDeleteAfter;

    /** Set only after every eligible R2 object was deleted. */
    @Column(name = "files_deleted_at")
    private LocalDateTime filesDeletedAt;

    @Column(name = "files_delete_attempts", nullable = false)
    @Builder.Default
    private Integer filesDeleteAttempts = 0;

    /** Internal cleanup diagnostics; never exposed through the customer API. */
    @Column(name = "files_delete_error", columnDefinition = "TEXT")
    private String filesDeleteError;
    
    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "upload_token_hash")
    private String uploadTokenHash;

    @Column(name = "upload_token_expires_at")
    private LocalDateTime uploadTokenExpiresAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "draft_expired_at")
    private LocalDateTime draftExpiredAt;
    
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();
    
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OrderStatusHistory> statusHistory = new ArrayList<>();
}
