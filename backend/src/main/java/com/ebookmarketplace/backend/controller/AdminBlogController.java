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
@RequestMapping("/api/v1/admin/blogs")
public class AdminBlogController {
    private final BlogService service;
    private final BlogImageStorageService images;
    public AdminBlogController(BlogService service, BlogImageStorageService images) { this.service = service; this.images = images; }
    @GetMapping public Page<BlogResponses.AdminPost> list(@RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="50") int size) { return service.adminPosts(Math.max(0,page), Math.max(1,size)); }
    @GetMapping("/{id}") public BlogResponses.AdminPost get(@PathVariable Long id) { return BlogResponses.admin(service.adminPost(id)); }
    @PostMapping public BlogResponses.AdminPost create(@Valid @RequestBody BlogRequests.Post request, @AuthenticationPrincipal Jwt jwt) { return BlogResponses.admin(service.create(request, jwt)); }
    @PutMapping("/{id}") public BlogResponses.AdminPost update(@PathVariable Long id, @Valid @RequestBody BlogRequests.Post request) { return BlogResponses.admin(service.update(id, request)); }
    @PostMapping("/{id}/publish") public BlogResponses.AdminPost publish(@PathVariable Long id) { return BlogResponses.admin(service.publish(id)); }
    @PostMapping("/{id}/unpublish") public BlogResponses.AdminPost unpublish(@PathVariable Long id) { return BlogResponses.admin(service.unpublish(id)); }
    @PatchMapping("/{id}/comments") public BlogResponses.AdminPost comments(@PathVariable Long id, @RequestBody BlogRequests.CommentsEnabled request) { return BlogResponses.admin(service.comments(id, request.enabled())); }
    @PostMapping(value="/{id}/image", consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public BlogResponses.AdminPost image(@PathVariable Long id, @RequestPart("image") MultipartFile file) throws IOException { return BlogResponses.admin(service.uploadImage(id, file)); }
    @DeleteMapping("/{id}/image") public BlogResponses.AdminPost removeImage(@PathVariable Long id) throws IOException { return BlogResponses.admin(service.removeImage(id)); }
    @GetMapping("/{id}/image") public ResponseEntity<ByteArrayResource> getImage(@PathVariable Long id) throws IOException { BlogPost p=service.adminPost(id); if(p.getFeaturedImageKey()==null) return ResponseEntity.notFound().build(); return ResponseEntity.ok().contentType(MediaType.parseMediaType(p.getFeaturedImageContentType())).body(new ByteArrayResource(images.read(p.getFeaturedImageKey()))); }
    @GetMapping("/comments/pending") public Page<BlogResponses.Comment> pending(@RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="100") int size) { return service.pending(Math.max(0,page), Math.max(1,size)); }
    @PostMapping("/comments/{id}/approve") public BlogResponses.Comment approve(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { return service.review(id, true, jwt); }
    @PostMapping("/comments/{id}/reject") public BlogResponses.Comment reject(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { return service.review(id, false, jwt); }
}
