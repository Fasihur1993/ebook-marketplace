package com.ebookmarketplace.backend.dto;

import com.ebookmarketplace.backend.entity.HeroCarouselCover;
import com.ebookmarketplace.backend.entity.HeroCarouselSlide;

import java.util.List;

public final class HeroCarouselResponses {
    private HeroCarouselResponses() {}

    public record Slide(
            Long id,
            int position,
            String eyebrow,
            String title,
            String description,
            List<Cover> covers
    ) {}

    public record Cover(int position, String title, String imageUrl) {}

    public static Slide slide(HeroCarouselSlide slide) {
        return new Slide(
                slide.getId(),
                slide.getPosition(),
                slide.getEyebrow(),
                slide.getTitle(),
                slide.getDescription(),
                slide.getCovers().stream().map(cover -> cover(slide.getId(), cover)).toList()
        );
    }

    private static Cover cover(Long slideId, HeroCarouselCover cover) {
        String imageUrl = cover.getImageKey() == null
                ? null
                : "/api/v1/hero-carousel/" + slideId + "/covers/" + cover.getPosition() + "/image";
        return new Cover(cover.getPosition(), cover.getTitle(), imageUrl);
    }
}
