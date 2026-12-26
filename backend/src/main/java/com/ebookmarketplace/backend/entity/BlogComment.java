package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "blog_comments")
public class BlogComment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false)
    private BlogPost post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 2000)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BlogCommentStatus status = BlogCommentStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected BlogComment() {}

    public BlogComment(BlogPost post, User user, String body) {
        this.post = post;
        this.user = user;
        this.body = body;
    }

    public void approve(User reviewer) {
        review(BlogCommentStatus.APPROVED, reviewer);
    }

    public void reject(User reviewer) {
        review(BlogCommentStatus.REJECTED, reviewer);
    }

    private void review(BlogCommentStatus nextStatus, User reviewer) {
        if (status != BlogCommentStatus.PENDING) {
            throw new IllegalStateException("Only pending comments can be reviewed");
        }
        status = nextStatus;
        reviewedBy = reviewer;
        reviewedAt = Instant.now();
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public BlogPost getPost() { return post; }
    public User getUser() { return user; }
    public String getBody() { return body; }
    public BlogCommentStatus getStatus() { return status; }
    public User getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
