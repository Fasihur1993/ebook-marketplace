package com.ebookmarketplace.backend.service;

import com.ebookmarketplace.backend.dto.HeroCarouselRequests;
import com.ebookmarketplace.backend.dto.HeroCarouselResponses;
import com.ebookmarketplace.backend.entity.HeroCarouselCover;
import com.ebookmarketplace.backend.entity.HeroCarouselSlide;
import com.ebookmarketplace.backend.exception.ResourceNotFoundException;
import com.ebookmarketplace.backend.repository.HeroCarouselSlideRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class HeroCarouselService {
    private static final Set<Integer> COVER_POSITIONS = Set.of(1, 2, 3);

    private final HeroCarouselSlideRepository slides;
    private final HeroCarouselImageStorageService images;

    public HeroCarouselService(HeroCarouselSlideRepository slides, HeroCarouselImageStorageService images) {
        this.slides = slides;
        this.images = images;
    }

    @Transactional(readOnly = true)
    public List<HeroCarouselResponses.Slide> publicSlides() {
        return slides.findAllByOrderByPositionAsc().stream().map(HeroCarouselResponses::slide).toList();
    }

    @Transactional(readOnly = true)
    public List<HeroCarouselResponses.Slide> adminSlides() {
        return publicSlides();
    }

    @Transactional
    public HeroCarouselResponses.Slide update(Long slideId, HeroCarouselRequests.UpdateSlide request) {
        HeroCarouselSlide slide = findSlide(slideId);
        Map<Integer, String> coverTitles = request.covers().stream()
                .collect(Collectors.toMap(HeroCarouselRequests.CoverTitle::position, HeroCarouselRequests.CoverTitle::title));
        if (!coverTitles.keySet().equals(COVER_POSITIONS)) {
            throw new IllegalArgumentException("Each slide must include cover positions 1, 2, and 3 exactly once");
        }
        slide.update(request.eyebrow(), request.title(), request.description(), coverTitles);
        return HeroCarouselResponses.slide(slide);
    }

    @Transactional
    public HeroCarouselResponses.Slide uploadCover(Long slideId, int position, MultipartFile file) throws IOException {
        if (!COVER_POSITIONS.contains(position)) throw new IllegalArgumentException("Cover position must be between 1 and 3");
        HeroCarouselSlide slide = findSlide(slideId);
        HeroCarouselCover cover = slide.coverAt(position);
        String newKey = images.store(slideId, position, file);
        String previousKey = cover.getImageKey();
        cover.setImage(newKey, file.getContentType());
        HeroCarouselResponses.Slide response = HeroCarouselResponses.slide(slide);
        if (previousKey != null) images.delete(previousKey);
        return response;
    }

    @Transactional(readOnly = true)
    public HeroCarouselImage image(Long slideId, int position) {
        if (!COVER_POSITIONS.contains(position)) throw new IllegalArgumentException("Cover position must be between 1 and 3");
        HeroCarouselCover cover = findSlide(slideId).coverAt(position);
        if (cover.getImageKey() == null) throw new ResourceNotFoundException("No custom image has been uploaded for this cover");
        return new HeroCarouselImage(cover.getImageKey(), cover.getImageContentType());
    }

    public byte[] readImage(String imageKey) throws IOException {
        return images.read(imageKey);
    }

    private HeroCarouselSlide findSlide(Long slideId) {
        return slides.findById(slideId).orElseThrow(() -> new ResourceNotFoundException("Hero carousel slide not found"));
    }

    public record HeroCarouselImage(String key, String contentType) {}
}
