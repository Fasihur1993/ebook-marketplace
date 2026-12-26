package com.ebookmarketplace.backend.dto;

import com.ebookmarketplace.backend.entity.BlogComment;
import com.ebookmarketplace.backend.entity.BlogPost;
import java.time.Instant;

public final class BlogResponses {
    private BlogResponses() {}
    public record PostSummary(Long id, String title, String slug, String excerpt, Instant publishedAt, boolean hasFeaturedImage) {}
    public record PostDetail(Long id, String title, String slug, String body, boolean commentsEnabled, Instant publishedAt, boolean hasFeaturedImage) {}
    public record AdminPost(Long id, String title, String slug, String body, String status, boolean commentsEnabled, Instant publishedAt, Instant createdAt, Instant updatedAt, boolean hasFeaturedImage) {}
    public record Comment(Long id, Long postId, String postTitle, String authorName, String body, String status, Instant createdAt) {}
    public static PostSummary summary(BlogPost p) { return new PostSummary(p.getId(), p.getTitle(), p.getSlug(), p.getBody().replaceAll("\\s+", " ").substring(0, Math.min(220, p.getBody().replaceAll("\\s+", " ").length())), p.getPublishedAt(), p.getFeaturedImageKey() != null); }
    public static PostDetail detail(BlogPost p) { return new PostDetail(p.getId(), p.getTitle(), p.getSlug(), p.getBody(), p.isCommentsEnabled(), p.getPublishedAt(), p.getFeaturedImageKey() != null); }
    public static AdminPost admin(BlogPost p) { return new AdminPost(p.getId(), p.getTitle(), p.getSlug(), p.getBody(), p.getStatus().name(), p.isCommentsEnabled(), p.getPublishedAt(), p.getCreatedAt(), p.getUpdatedAt(), p.getFeaturedImageKey() != null); }
    public static Comment comment(BlogComment c) { return new Comment(c.getId(), c.getPost().getId(), c.getPost().getTitle(), c.getUser().getFullName(), c.getBody(), c.getStatus().name(), c.getCreatedAt()); }
}
