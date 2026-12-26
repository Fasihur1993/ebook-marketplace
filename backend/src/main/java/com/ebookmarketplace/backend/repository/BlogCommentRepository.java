package com.ebookmarketplace.backend.repository;

import com.ebookmarketplace.backend.entity.BlogComment;
import com.ebookmarketplace.backend.entity.BlogCommentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlogCommentRepository extends JpaRepository<BlogComment, Long> {
    Page<BlogComment> findAllByPostIdAndStatus(Long postId, BlogCommentStatus status, Pageable pageable);
    Page<BlogComment> findAllByStatus(BlogCommentStatus status, Pageable pageable);
}
