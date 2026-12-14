package com.polaroid.service;

import com.polaroid.model.Order;
import com.polaroid.model.enums.OrderStatus;
import com.polaroid.model.enums.PaymentStatus;
import com.polaroid.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentCleanupService {

    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final EmailService emailService;

    /** Statuses that still expect money from the customer. */
    private static final List<PaymentStatus> AWAITING_PAYMENT_STATUSES =
            List.of(PaymentStatus.PENDING, PaymentStatus.FAILED);

    @Value("${app.payment.expiration-hours:24}")
    private int expirationHours;

    @Value("${app.payment.reminder-hours:14}")
    private int reminderHours;

    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void cleanupExpiredPayments() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expirationThreshold = now.minusHours(expirationHours);
        LocalDateTime reminderThreshold = now.minusHours(reminderHours);

        List<Order> expiredOrders = orderRepository.findByPaymentStatusInAndCreatedAtBefore(
                AWAITING_PAYMENT_STATUSES, expirationThreshold);

        for (Order order : expiredOrders) {
            if (!awaitingPayment(order)) continue;
            // A reopened order or a re-issued payment link gets a fresh window; createdAt is unchanged.
            if (paymentWindowStart(order).isAfter(expirationThreshold)) continue;
            try {
                order.setStatus(OrderStatus.CANCELLED);
                order.setCancelledAt(LocalDateTime.now());
                order.setCancelReason("Auto-cancelled: payment not received within " + expirationHours + " hours");
                orderService.applyCancellationRetention(order);
                orderRepository.save(order);
                log.info("Auto-cancelled unpaid order {} (created {})", order.getOrderNumber(), order.getCreatedAt());
            } catch (Exception e) {
                log.error("Failed to auto-cancel order {}: {}", order.getOrderNumber(), e.getMessage());
            }
        }

        List<Order> reminderOrders = orderRepository.findByPaymentStatusInAndCreatedAtBefore(
                AWAITING_PAYMENT_STATUSES, reminderThreshold);

        for (Order order : reminderOrders) {
            LocalDateTime windowStart = paymentWindowStart(order);
            if (awaitingPayment(order)
                    && order.getPaymentReminderSentAt() == null
                    && windowStart.isAfter(expirationThreshold)
                    && !windowStart.isAfter(reminderThreshold)) {
                log.info("Payment reminder needed for order {} (window started {}, customer {})",
                        order.getOrderNumber(), windowStart, order.getCustomerEmail());
                if (emailService.sendPaymentReminder(order)) {
                    order.setPaymentReminderSentAt(now);
                    orderRepository.save(order);
                }
            }
        }
    }

    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void remindMissingPhotos() {
        LocalDateTime now = LocalDateTime.now();
        for (Order order : orderRepository.findByPaymentStatusAndCreatedAtBefore(PaymentStatus.PAID, now.minusHours(24))) {
            if (order.getStatus() != OrderStatus.PENDING || order.getUploadReminderSentAt() != null
                    || order.getPaidAt() == null || order.getPaidAt().isAfter(now.minusHours(24))
                    || Fulfillment.photosComplete(order, new com.fasterxml.jackson.databind.ObjectMapper())) continue;
            if (emailService.sendUploadReminder(order)) {
                order.setUploadReminderSentAt(now);
                orderRepository.save(order);
            }
        }
    }

    static boolean awaitingPayment(Order order) {
        boolean unpaid = order.getPaymentStatus() == PaymentStatus.PENDING
                || order.getPaymentStatus() == PaymentStatus.FAILED;
        if (!unpaid) return false;
        // FAILED orders that predate payment_link_issued_at (or never had a bill re-issued)
        // keep their photos until an admin decides; only bill issuance on the current code
        // starts a FAILED order's expiry clock.
        if (order.getPaymentStatus() == PaymentStatus.FAILED && order.getPaymentLinkIssuedAt() == null) return false;
        return (order.getStatus() == OrderStatus.PENDING || order.getStatus() == OrderStatus.DRAFT)
                && (order.getPaymentProofUrl() == null || order.getPaymentProofUrl().isBlank()
                    || "REJECTED".equals(order.getPaymentReviewStatus()));
    }

    /** Start of the current payment window: latest of creation, reopen and re-issued link. */
    static LocalDateTime paymentWindowStart(Order order) {
        LocalDateTime start = order.getCreatedAt();
        if (order.getReopenedAt() != null && (start == null || order.getReopenedAt().isAfter(start))) {
            start = order.getReopenedAt();
        }
        if (order.getPaymentLinkIssuedAt() != null && (start == null || order.getPaymentLinkIssuedAt().isAfter(start))) {
            start = order.getPaymentLinkIssuedAt();
        }
        return start;
    }

    private void sendPaymentReminder(Order order) {
        emailService.sendPaymentReminder(order);
    }
}
