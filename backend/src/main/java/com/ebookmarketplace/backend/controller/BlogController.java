package com.ebookmarketplace.backend.controller;

import com.ebookmarketplace.backend.dto.*;
import com.ebookmarketplace.backend.entity.BlogPost;
import com.ebookmarketplace.backend.service.BlogImageStorageService;
import com.ebookmarketplace.backend.service.BlogService;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

@RestController
@RequestMapping("/api/v1/blogs")
public class BlogController {
    private final BlogService service;
    private final BlogImageStorageService images;
    public BlogController(BlogService service, BlogImageStorageService images) { this.service = service; this.images = images; }
    @GetMapping public Page<BlogResponses.PostSummary> list(@RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="12") int size) { return service.publicPosts(Math.max(0,page), Math.max(1,size)); }
    @GetMapping("/{slug}") public BlogResponses.PostDetail detail(@PathVariable String slug) { return service.publicPost(slug); }
    @GetMapping("/{slug}/comments") public Page<BlogResponses.Comment> comments(@PathVariable String slug, @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="50") int size) { return service.publicComments(slug, Math.max(0,page), Math.max(1,size)); }
    @PostMapping("/{slug}/comments") public BlogResponses.Comment comment(@PathVariable String slug, @Valid @RequestBody BlogRequests.Comment request, @AuthenticationPrincipal Jwt jwt) { return service.addComment(slug, request, jwt); }
    @GetMapping("/{slug}/image") public ResponseEntity<ByteArrayResource> image(@PathVariable String slug) throws IOException {
        BlogPost post = service.publishedEntity(slug);
        if (post.getFeaturedImageKey() == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(post.getFeaturedImageContentType())).body(new ByteArrayResource(images.read(post.getFeaturedImageKey())));
    }
}
