package com.ebookmarketplace.backend.dto;

import com.ebookmarketplace.backend.entity.BindingType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record PhysicalBookRequest(
        @NotBlank @Size(max=200) String title,
        @NotBlank @Size(max=5000) String description,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        @NotNull Long categoryId,
        @NotBlank @Size(max=80) String sku,
        @Size(max=20) String isbnPrint,
        @NotNull BindingType bindingType,
        @Min(0) int stockQuantity,
        @Min(1) int weightGrams,
        @Min(1) int lengthMm,
        @Min(1) int widthMm,
        @Min(1) int heightMm) {}
