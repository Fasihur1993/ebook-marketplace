package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "physical_book_preview_images", uniqueConstraints =
        @UniqueConstraint(name = "uk_physical_book_preview_position", columnNames = {"physical_book_id", "position"}))
public class PhysicalBookPreviewImage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "physical_book_id", nullable = false) private PhysicalBook physicalBook;
    @Column(nullable = false) private int position;
    @Column(name = "image_storage_path", nullable = false, length = 500) private String imageStoragePath;
    @Column(name = "image_content_type", nullable = false, length = 100) private String imageContentType;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected PhysicalBookPreviewImage() {}

    public PhysicalBookPreviewImage(PhysicalBook physicalBook, int position, String imageStoragePath, String imageContentType) {
        this.physicalBook = physicalBook;
        this.position = position;
        this.imageStoragePath = imageStoragePath;
        this.imageContentType = imageContentType;
    }

    @PrePersist protected void onCreate() { createdAt = Instant.now(); }
    public void replaceImage(String imageStoragePath, String imageContentType) {
        this.imageStoragePath = imageStoragePath;
        this.imageContentType = imageContentType;
    }
    public Long getId() { return id; }
    public PhysicalBook getPhysicalBook() { return physicalBook; }
    public int getPosition() { return position; }
    public String getImageStoragePath() { return imageStoragePath; }
    public String getImageContentType() { return imageContentType; }
}
