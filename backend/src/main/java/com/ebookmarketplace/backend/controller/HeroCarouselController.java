package com.ebookmarketplace.backend.controller;

import com.ebookmarketplace.backend.dto.ApiResponse;
import com.ebookmarketplace.backend.dto.HeroCarouselResponses;
import com.ebookmarketplace.backend.service.HeroCarouselService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/hero-carousel")
public class HeroCarouselController {
    private final HeroCarouselService service;

    public HeroCarouselController(HeroCarouselService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<HeroCarouselResponses.Slide>> slides() {
        return ApiResponse.success("Hero carousel retrieved successfully", service.publicSlides());
    }

    @GetMapping("/{slideId}/covers/{position}/image")
    public ResponseEntity<ByteArrayResource> image(@PathVariable Long slideId, @PathVariable int position) throws IOException {
        HeroCarouselService.HeroCarouselImage image = service.image(slideId, position);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .body(new ByteArrayResource(service.readImage(image.key())));
    }
}
