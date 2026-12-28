package com.ebookmarketplace.backend.controller;

import com.ebookmarketplace.backend.dto.*;
import com.ebookmarketplace.backend.service.PhysicalBookService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

@RestController @RequestMapping("/api/v1/admin/physical-books")
public class AdminPhysicalBookController {
    private final PhysicalBookService service;
    public AdminPhysicalBookController(PhysicalBookService service){this.service=service;}
    @GetMapping public Page<PhysicalBookResponse> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size){return service.adminList(page,size);}
    @GetMapping("/{id}") public PhysicalBookResponse get(@PathVariable Long id){return service.getResponse(id);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public PhysicalBookResponse create(@Valid @RequestBody PhysicalBookRequest request,@AuthenticationPrincipal Jwt jwt){return service.create(request,jwt.getSubject());}
    @PutMapping("/{id}") public PhysicalBookResponse update(@PathVariable Long id,@Valid @RequestBody PhysicalBookRequest request){return service.update(id,request);}
    @PutMapping(value="/{id}/cover",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public PhysicalBookResponse uploadCover(@PathVariable Long id,@RequestPart("image") MultipartFile image)throws IOException{return service.uploadCover(id,image);}
    @PutMapping(value="/{id}/previews/{position}",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public PhysicalBookResponse uploadPreview(@PathVariable Long id,@PathVariable int position,@RequestPart("image") MultipartFile image)throws IOException{return service.uploadPreview(id,position,image);}
    @DeleteMapping("/{id}/previews/{position}")
    public PhysicalBookResponse deletePreview(@PathVariable Long id,@PathVariable int position)throws IOException{return service.deletePreview(id,position);}
    @GetMapping("/{id}/cover") public ResponseEntity<ByteArrayResource> getCover(@PathVariable Long id)throws IOException{return image(service.adminCover(id));}
    @GetMapping("/{id}/previews/{position}") public ResponseEntity<ByteArrayResource> getPreview(@PathVariable Long id,@PathVariable int position)throws IOException{return image(service.adminPreview(id,position));}
    @PostMapping("/{id}/publish") public PhysicalBookResponse publish(@PathVariable Long id){return service.publish(id);}
    @PostMapping("/{id}/unpublish") public PhysicalBookResponse unpublish(@PathVariable Long id){return service.unpublish(id);}
    private ResponseEntity<ByteArrayResource> image(PhysicalBookService.ImageFile image)throws IOException{return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.contentType())).cacheControl(CacheControl.noStore()).header("X-Content-Type-Options","nosniff").body(new ByteArrayResource(service.readImage(image.key())));}
}
