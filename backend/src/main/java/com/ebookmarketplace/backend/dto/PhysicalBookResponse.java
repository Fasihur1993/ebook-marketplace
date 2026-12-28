package com.ebookmarketplace.backend.dto;

import com.ebookmarketplace.backend.entity.PhysicalBook;
import com.ebookmarketplace.backend.entity.PhysicalBookPreviewImage;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PhysicalBookResponse(Long id, String title, String slug, String description,
        BigDecimal price, String currency, Long categoryId, String categoryName, String sku,
        String isbnPrint, String bindingType, int stockQuantity, int reservedQuantity,
        int availableQuantity, int weightGrams, int lengthMm, int widthMm, int heightMm,
        String status, boolean requiresShipping, Instant publishedAt, String coverImageUrl,
        List<PreviewImage> previewImages) {
    public record PreviewImage(int position, String imageUrl) {}

    public static PhysicalBookResponse from(PhysicalBook b, List<PhysicalBookPreviewImage> previews) {
        return new PhysicalBookResponse(b.getId(), b.getTitle(), b.getSlug(), b.getDescription(), b.getPrice(), b.getCurrency(),
                b.getCategory().getId(), b.getCategory().getName(), b.getSku(), b.getIsbnPrint(), b.getBindingType().name(),
                b.getStockQuantity(), b.getReservedQuantity(), b.getAvailableQuantity(), b.getWeightGrams(), b.getLengthMm(),
                b.getWidthMm(), b.getHeightMm(), b.getStatus().name(), true, b.getPublishedAt(),
                b.getCoverImagePath() == null ? null : "/api/v1/physical-books/" + b.getId() + "/cover",
                previews.stream().map(preview -> new PreviewImage(preview.getPosition(),
                        "/api/v1/physical-books/" + b.getId() + "/previews/" + preview.getPosition())).toList());
    }
}
