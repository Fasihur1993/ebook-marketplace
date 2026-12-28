package com.ebookmarketplace.backend.controller;

import com.ebookmarketplace.backend.dto.ApiResponse;
import com.ebookmarketplace.backend.dto.HeroCarouselRequests;
import com.ebookmarketplace.backend.dto.HeroCarouselResponses;
import com.ebookmarketplace.backend.service.HeroCarouselService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/hero-carousel")
public class AdminHeroCarouselController {
    private final HeroCarouselService service;

    public AdminHeroCarouselController(HeroCarouselService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<HeroCarouselResponses.Slide>> slides() {
        return ApiResponse.success("Hero carousel retrieved successfully", service.adminSlides());
    }

    @PutMapping("/{slideId}")
    public ApiResponse<HeroCarouselResponses.Slide> update(
            @PathVariable Long slideId,
            @Valid @RequestBody HeroCarouselRequests.UpdateSlide request
    ) {
        return ApiResponse.success("Hero carousel slide saved successfully", service.update(slideId, request));
    }

    @PutMapping(value = "/{slideId}/covers/{position}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<HeroCarouselResponses.Slide> uploadImage(
            @PathVariable Long slideId,
            @PathVariable int position,
            @RequestPart("image") MultipartFile image
    ) throws IOException {
        return ApiResponse.success("Hero carousel image uploaded successfully", service.uploadCover(slideId, position, image));
    }
}
