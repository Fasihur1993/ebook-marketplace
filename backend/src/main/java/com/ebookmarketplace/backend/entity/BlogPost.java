package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "blog_posts")
public class BlogPost {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, unique = true, length = 240)
    private String slug;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BlogPostStatus status = BlogPostStatus.DRAFT;

    @Column(name = "comments_enabled", nullable = false)
    private boolean commentsEnabled = true;

    @Column(name = "featured_image_key", length = 500)
    private String featuredImageKey;

    @Column(name = "featured_image_content_type", length = 100)
    private String featuredImageContentType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BlogPost() {}

    public BlogPost(String title, String slug, String body, User createdBy) {
        this.title = title;
        this.slug = slug;
        this.body = body;
        this.createdBy = createdBy;
    }

    public void update(String title, String body) {
        this.title = title;
        this.body = body;
    }

    public void publish() {
        this.status = BlogPostStatus.PUBLISHED;
        this.publishedAt = Instant.now();
    }

    public void unpublish() {
        if (status != BlogPostStatus.PUBLISHED) {
            throw new IllegalStateException("Only published posts can be unpublished");
        }
        this.status = BlogPostStatus.UNPUBLISHED;
    }

    public void setCommentsEnabled(boolean commentsEnabled) {
        this.commentsEnabled = commentsEnabled;
    }

    public void setFeaturedImage(String key, String contentType) {
        this.featuredImageKey = key;
        this.featuredImageContentType = contentType;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getSlug() { return slug; }
    public String getBody() { return body; }
    public BlogPostStatus getStatus() { return status; }
    public boolean isCommentsEnabled() { return commentsEnabled; }
    public String getFeaturedImageKey() { return featuredImageKey; }
    public String getFeaturedImageContentType() { return featuredImageContentType; }
    public User getCreatedBy() { return createdBy; }
    public Instant getPublishedAt() { return publishedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
