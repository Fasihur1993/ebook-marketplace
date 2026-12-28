package com.ebookmarketplace.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record OrderResponse(
        Long orderId,
        BigDecimal totalAmount,
        String currency,
        String status,
        List<OrderItemResponse> items,
        PaymentResponse payment,
        Instant createdAt,
        BigDecimal subtotal,
        BigDecimal shippingFee,
        Map<String, String> shippingAddressSnapshot) {
    public OrderResponse(Long orderId, BigDecimal totalAmount, String currency, String status,
            List<OrderItemResponse> items, PaymentResponse payment, Instant createdAt) {
        this(orderId, totalAmount, currency, status, items, payment, createdAt, totalAmount, BigDecimal.ZERO, null);
    }
}
