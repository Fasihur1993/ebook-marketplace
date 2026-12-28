package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "hero_carousel_slides")
public class HeroCarouselSlide {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private int position;

    @Column(nullable = false, length = 120)
    private String eyebrow;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    @OneToMany(mappedBy = "slide", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("position ASC")
    private List<HeroCarouselCover> covers = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected HeroCarouselSlide() {}

    public void update(String eyebrow, String title, String description, Map<Integer, String> coverTitles) {
        this.eyebrow = eyebrow.trim();
        this.title = title.trim();
        this.description = description.trim();
        for (Map.Entry<Integer, String> update : coverTitles.entrySet()) {
            coverAt(update.getKey()).setTitle(update.getValue().trim());
        }
    }

    public HeroCarouselCover coverAt(int coverPosition) {
        return covers.stream()
                .filter(cover -> cover.getPosition() == coverPosition)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Cover position must be between 1 and 3"));
    }

    public Long getId() { return id; }
    public int getPosition() { return position; }
    public String getEyebrow() { return eyebrow; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public List<HeroCarouselCover> getCovers() {
        return covers.stream().sorted(Comparator.comparingInt(HeroCarouselCover::getPosition)).toList();
    }
    public Instant getUpdatedAt() { return updatedAt; }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
