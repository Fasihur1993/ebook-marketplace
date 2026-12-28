package com.ebookmarketplace.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class HeroCarouselRequests {
    private HeroCarouselRequests() {}

    public record UpdateSlide(
            @NotBlank @Size(max = 120) String eyebrow,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 1000) String description,
            @NotEmpty @Size(min = 3, max = 3) List<@Valid CoverTitle> covers
    ) {}

    public record CoverTitle(
            @Min(1) @Max(3) int position,
            @NotBlank @Size(max = 120) String title
    ) {}
}
