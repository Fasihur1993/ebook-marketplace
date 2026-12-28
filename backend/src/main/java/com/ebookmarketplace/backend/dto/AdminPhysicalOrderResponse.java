package com.ebookmarketplace.backend.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AdminPhysicalOrderResponse(Long orderId, String customerName, String customerEmail,
        Instant createdAt, Map<String, String> shippingAddressSnapshot, List<OrderItemResponse> items) {}
