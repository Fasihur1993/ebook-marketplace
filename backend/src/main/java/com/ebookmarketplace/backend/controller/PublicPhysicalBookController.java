package com.ebookmarketplace.backend.controller;

import com.ebookmarketplace.backend.dto.*;
import com.ebookmarketplace.backend.entity.PhysicalBook;
import com.ebookmarketplace.backend.service.PhysicalBookService;
import org.springframework.data.domain.Page;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;

@RestController @RequestMapping("/api/v1/physical-books")
public class PublicPhysicalBookController {
    private final PhysicalBookService service;
    public PublicPhysicalBookController(PhysicalBookService service){this.service=service;}
    @GetMapping public ResponseEntity<ApiResponse<Page<PhysicalBookResponse>>> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="12") int size,@RequestParam(required=false) String search){return ResponseEntity.ok(ApiResponse.success("Physical books retrieved",service.publicList(page,size,search)));}
    @GetMapping("/{slug}") public ResponseEntity<ApiResponse<PhysicalBookResponse>> get(@PathVariable String slug){return ResponseEntity.ok(ApiResponse.success("Physical book retrieved",service.publicGet(slug)));}
    @GetMapping("/{id}/cover") public ResponseEntity<ByteArrayResource> cover(@PathVariable Long id)throws IOException{return image(service.publicCover(id));}
    @GetMapping("/{id}/previews/{position}") public ResponseEntity<ByteArrayResource> preview(@PathVariable Long id,@PathVariable int position)throws IOException{return image(service.publicPreview(id,position));}
    private ResponseEntity<ByteArrayResource> image(PhysicalBookService.ImageFile image)throws IOException{return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.contentType())).cacheControl(CacheControl.noStore()).header("X-Content-Type-Options","nosniff").body(new ByteArrayResource(service.readImage(image.key())));}
}
