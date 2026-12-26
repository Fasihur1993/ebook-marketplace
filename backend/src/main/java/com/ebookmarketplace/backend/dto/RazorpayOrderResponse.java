package com.ebookmarketplace.backend.dto;

public record RazorpayOrderResponse(
        Long paymentId,
        String keyId,
        String providerOrderId,
        long amount,
        String currency,
        String mode) {}
