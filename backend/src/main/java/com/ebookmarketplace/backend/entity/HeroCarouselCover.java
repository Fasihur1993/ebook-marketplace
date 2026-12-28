package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "hero_carousel_covers", uniqueConstraints = @UniqueConstraint(columnNames = {"slide_id", "position"}))
public class HeroCarouselCover {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slide_id", nullable = false)
    private HeroCarouselSlide slide;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(name = "image_key", length = 500)
    private String imageKey;

    @Column(name = "image_content_type", length = 100)
    private String imageContentType;

    protected HeroCarouselCover() {}

    public void setTitle(String title) { this.title = title; }
    public void setImage(String imageKey, String imageContentType) {
        this.imageKey = imageKey;
        this.imageContentType = imageContentType;
    }

    public Long getId() { return id; }
    public int getPosition() { return position; }
    public String getTitle() { return title; }
    public String getImageKey() { return imageKey; }
    public String getImageContentType() { return imageContentType; }
}
