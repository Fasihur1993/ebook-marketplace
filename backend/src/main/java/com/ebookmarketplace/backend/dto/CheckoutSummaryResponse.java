package com.ebookmarketplace.backend.dto;

import java.math.BigDecimal;

public record CheckoutSummaryResponse(BigDecimal subtotal, BigDecimal discount, BigDecimal shippingFee,
        BigDecimal totalAmount, String currency, int itemCount, int distinctBookCount) {}
