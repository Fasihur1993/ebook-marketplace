package com.ebookmarketplace.backend.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long ebookId,
        String ebookTitle,
        Long authorId,
        BigDecimal unitPrice,
        String currency,
        Integer quantity,
        String productType,
        Long physicalBookId,
        String fulfillmentStatus,
        String courierName,
        String trackingNumber,
        String trackingUrl,
        Long orderItemId) {
    public OrderItemResponse(Long ebookId, String ebookTitle, Long authorId, BigDecimal unitPrice, String currency,
            Integer quantity, String productType, Long physicalBookId, String fulfillmentStatus, String courierName,
            String trackingNumber, String trackingUrl) {
        this(ebookId, ebookTitle, authorId, unitPrice, currency, quantity, productType, physicalBookId,
                fulfillmentStatus, courierName, trackingNumber, trackingUrl, null);
    }
    public OrderItemResponse(Long ebookId, String ebookTitle, Long authorId, BigDecimal unitPrice, String currency, Integer quantity) {
        this(ebookId, ebookTitle, authorId, unitPrice, currency, quantity, "DIGITAL", null, null, null, null, null, null);
    }
}
