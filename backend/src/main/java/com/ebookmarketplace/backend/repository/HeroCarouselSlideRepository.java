package com.ebookmarketplace.backend.repository;

import com.ebookmarketplace.backend.entity.HeroCarouselSlide;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HeroCarouselSlideRepository extends JpaRepository<HeroCarouselSlide, Long> {
    List<HeroCarouselSlide> findAllByOrderByPositionAsc();
}
