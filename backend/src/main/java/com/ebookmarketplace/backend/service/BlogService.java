package com.ebookmarketplace.backend.service;

import com.ebookmarketplace.backend.dto.BlogRequests;
import com.ebookmarketplace.backend.dto.BlogResponses;
import com.ebookmarketplace.backend.entity.*;
import com.ebookmarketplace.backend.exception.ResourceNotFoundException;
import com.ebookmarketplace.backend.repository.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

@Service
public class BlogService {
    private final BlogPostRepository posts;
    private final BlogCommentRepository comments;
    private final CurrentUserService currentUser;
    private final BlogImageStorageService images;
    public BlogService(BlogPostRepository posts, BlogCommentRepository comments, CurrentUserService currentUser, BlogImageStorageService images) {
        this.posts = posts; this.comments = comments; this.currentUser = currentUser; this.images = images;
    }
    @Transactional(readOnly = true)
    public Page<BlogResponses.PostSummary> publicPosts(int page, int size) {
        return posts.findAllByStatus(BlogPostStatus.PUBLISHED, PageRequest.of(page, Math.min(size, 30), Sort.by(Sort.Direction.DESC, "publishedAt"))).map(BlogResponses::summary);
    }
    @Transactional(readOnly = true)
    public BlogResponses.PostDetail publicPost(String slug) { return BlogResponses.detail(published(slug)); }
    @Transactional(readOnly = true)
    public Page<BlogResponses.Comment> publicComments(String slug, int page, int size) {
        BlogPost post = published(slug);
        return comments.findAllByPostIdAndStatus(post.getId(), BlogCommentStatus.APPROVED, PageRequest.of(page, Math.min(size, 50), Sort.by("createdAt"))).map(BlogResponses::comment);
    }
    @Transactional
    public BlogResponses.Comment addComment(String slug, BlogRequests.Comment request, org.springframework.security.oauth2.jwt.Jwt jwt) {
        BlogPost post = published(slug);
        if (!post.isCommentsEnabled()) throw new IllegalStateException("Comments are closed for this post");
        BlogComment comment = comments.save(new BlogComment(post, currentUser.getRequiredUser(jwt), request.body().trim()));
        return BlogResponses.comment(comment);
    }
    @Transactional(readOnly = true)
    public Page<BlogResponses.AdminPost> adminPosts(int page, int size) { return posts.findAll(PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "updatedAt"))).map(BlogResponses::admin); }
    @Transactional(readOnly = true)
    public BlogPost adminPost(Long id) { return posts.findById(id).orElseThrow(() -> new ResourceNotFoundException("Blog post not found")); }
    @Transactional(readOnly = true)
    public BlogPost publishedEntity(String slug) { return published(slug); }
    @Transactional
    public BlogPost create(BlogRequests.Post request, org.springframework.security.oauth2.jwt.Jwt jwt) {
        String slug = slug(request.title());
        String base = slug; int i = 2;
        while (posts.existsBySlug(slug)) slug = base + "-" + i++;
        return posts.save(new BlogPost(request.title().trim(), slug, request.body().trim(), currentUser.getRequiredUser(jwt)));
    }
    @Transactional
    public BlogPost update(Long id, BlogRequests.Post request) { BlogPost post = adminPost(id); post.update(request.title().trim(), request.body().trim()); return post; }
    @Transactional public BlogPost publish(Long id) { BlogPost p = adminPost(id); p.publish(); return p; }
    @Transactional public BlogPost unpublish(Long id) { BlogPost p = adminPost(id); p.unpublish(); return p; }
    @Transactional public BlogPost comments(Long id, boolean enabled) { BlogPost p = adminPost(id); p.setCommentsEnabled(enabled); return p; }
    @Transactional
    public BlogPost uploadImage(Long id, MultipartFile file) throws IOException { BlogPost p = adminPost(id); String old = p.getFeaturedImageKey(); String key = images.store(id, file); p.setFeaturedImage(key, file.getContentType()); if (old != null) images.delete(old); return p; }
    @Transactional public BlogPost removeImage(Long id) throws IOException { BlogPost p = adminPost(id); if (p.getFeaturedImageKey() != null) images.delete(p.getFeaturedImageKey()); p.setFeaturedImage(null, null); return p; }
    @Transactional(readOnly = true) public Page<BlogResponses.Comment> pending(int page, int size) { return comments.findAllByStatus(BlogCommentStatus.PENDING, PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt"))).map(BlogResponses::comment); }
    @Transactional public BlogResponses.Comment review(Long id, boolean approve, org.springframework.security.oauth2.jwt.Jwt jwt) { BlogComment c = comments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Comment not found")); User reviewer = currentUser.getRequiredUser(jwt); if (approve) c.approve(reviewer); else c.reject(reviewer); return BlogResponses.comment(c); }
    private BlogPost published(String slug) { return posts.findBySlugAndStatus(slug, BlogPostStatus.PUBLISHED).orElseThrow(() -> new ResourceNotFoundException("Blog post not found")); }
    private static String slug(String title) { String s = title.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", ""); return s.isBlank() ? "journal" : s.substring(0, Math.min(s.length(), 200)); }
}
