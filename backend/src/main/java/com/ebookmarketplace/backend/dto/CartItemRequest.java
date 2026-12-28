package com.ebookmarketplace.backend.dto;

import com.ebookmarketplace.backend.entity.CartProductType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CartItemRequest(@NotNull CartProductType productType, @NotNull Long productId, @Min(1) int quantity) {}
