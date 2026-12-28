package com.ebookmarketplace.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CustomerOrderHistoryResponse(
        Long orderId,
        BigDecimal totalAmount,
        String currency,
        String status,
        List<OrderItemResponse> items,
        CustomerPaymentAttemptResponse latestPayment,
        Instant createdAt,
        Instant paidAt,
        BigDecimal subtotal,
        BigDecimal shippingFee,
        Map<String, String> shippingAddressSnapshot) {
    public CustomerOrderHistoryResponse(Long orderId, BigDecimal totalAmount, String currency, String status,
            List<OrderItemResponse> items, CustomerPaymentAttemptResponse latestPayment, Instant createdAt, Instant paidAt) {
        this(orderId, totalAmount, currency, status, items, latestPayment, createdAt, paidAt, totalAmount, BigDecimal.ZERO, null);
    }
}
