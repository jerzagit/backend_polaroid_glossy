package com.polaroid.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.polaroid.exception.BadRequestException;
import com.polaroid.model.Order;
import com.polaroid.model.enums.OrderStatus;
import com.polaroid.model.enums.PaymentStatus;
import com.polaroid.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PaymentServiceBillingTest {

    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final RestTemplate restTemplate = mock(RestTemplate.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CatalogPricingService catalogPricingService = mock(CatalogPricingService.class);
    private final OrderService orderService = mock(OrderService.class);

    private PaymentService service() {
        PaymentService service = new PaymentService(orderRepository, restTemplate, objectMapper, catalogPricingService, orderService);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "toyyibpaySecretKey", "test-secret");
        org.springframework.test.util.ReflectionTestUtils.setField(service, "categoryCode", "test-category");
        org.springframework.test.util.ReflectionTestUtils.setField(service, "returnUrl", "https://polaroidglossy.my/payment-status");
        org.springframework.test.util.ReflectionTestUtils.setField(service, "callbackUrl", "https://polaroid-glossy-backend.fly.dev/api/webhooks/toyyibpay");
        return service;
    }

    private Order unpaidOrder(String orderNumber, OrderStatus status, PaymentStatus paymentStatus) {
        return Order.builder()
                .id(UUID.randomUUID())
                .orderNumber(orderNumber)
                .status(status)
                .paymentStatus(paymentStatus)
                .customerName("Nidhi Joshi")
                .customerEmail("tannu.nidhi99@gmail.com")
                .customerPhone("1125185810")
                .total(new BigDecimal("25.00"))
                .paymentReminderSentAt(LocalDateTime.now().minusHours(20))
                .build();
    }

    @Test
    void reissuedBillRestartsThePaymentWindowAndClearsTheFailedState() {
        Order order = unpaidOrder("PG-1", OrderStatus.PENDING, PaymentStatus.FAILED);
        when(orderRepository.findByOrderNumber("PG-1")).thenReturn(Optional.of(order));
        when(restTemplate.postForObject(anyString(), any(), eq(String.class)))
                .thenReturn("[{\"BillCode\":\"newcode1\"}]");
        when(orderRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Map<String, String> payment = service().reissuePaymentLink("PG-1", "admin@polaroidglossy.my");

        assertEquals("newcode1", payment.get("billCode"));
        assertEquals("https://toyyibpay.com/newcode1", payment.get("paymentUrl"));
        assertEquals("newcode1", order.getToyyibpayRef());
        assertEquals(PaymentStatus.PENDING, order.getPaymentStatus());
        assertNotNull(order.getPaymentLinkIssuedAt());
        assertNull(order.getPaymentReminderSentAt());
        verify(orderService).recordPaymentLinkReissued("PG-1", "admin@polaroidglossy.my");
    }

    @Test
    void paidOrderIsNeverRebilled() {
        Order order = unpaidOrder("PG-2", OrderStatus.PENDING, PaymentStatus.PAID);
        when(orderRepository.findByOrderNumber("PG-2")).thenReturn(Optional.of(order));

        assertThrows(BadRequestException.class, () -> service().reissuePaymentLink("PG-2", "admin@polaroidglossy.my"));

        verifyNoInteractions(restTemplate);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancelledOrderMustBeReopenedBeforeANewBill() {
        Order order = unpaidOrder("PG-3", OrderStatus.CANCELLED, PaymentStatus.PENDING);
        when(orderRepository.findByOrderNumber("PG-3")).thenReturn(Optional.of(order));

        assertThrows(BadRequestException.class, () -> service().reissuePaymentLink("PG-3", "admin@polaroidglossy.my"));

        verifyNoInteractions(restTemplate);
        verify(orderService, never()).recordPaymentLinkReissued(anyString(), anyString());
    }
}
