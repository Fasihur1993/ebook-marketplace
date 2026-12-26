package com.ebookmarketplace.backend.repository;

import com.ebookmarketplace.backend.entity.BlogPost;
import com.ebookmarketplace.backend.entity.BlogPostStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BlogPostRepository extends JpaRepository<BlogPost, Long> {
    Optional<BlogPost> findBySlugAndStatus(String slug, BlogPostStatus status);
    boolean existsBySlug(String slug);
    Page<BlogPost> findAllByStatus(BlogPostStatus status, Pageable pageable);
}
