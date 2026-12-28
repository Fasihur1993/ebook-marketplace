package com.ebookmarketplace.backend.dto;

import com.ebookmarketplace.backend.entity.CartProductType;
import java.math.BigDecimal;

public record CartItemResponse(CartProductType productType, Long productId, String title, String slug,
        BigDecimal unitPrice, String currency, int quantity, Integer availableQuantity, boolean requiresShipping) {}
