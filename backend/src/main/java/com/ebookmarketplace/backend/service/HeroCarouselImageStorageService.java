package com.ebookmarketplace.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Service
public class HeroCarouselImageStorageService {
    private final Path root;
    private final long maxBytes;

    public HeroCarouselImageStorageService(
            @Value("${hero-carousel.storage.location:./private-storage/hero-carousel}") String location,
            @Value("${hero-carousel.storage.max-image-size-bytes:5242880}") long maxBytes
    ) throws IOException {
        this.root = Paths.get(location).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
        Files.createDirectories(root);
    }

    public String store(Long slideId, int position, MultipartFile image) throws IOException {
        if (image == null || image.isEmpty() || image.getSize() > maxBytes) {
            throw new IllegalArgumentException("Image must be non-empty and at most 5 MB");
        }
        String contentType = image.getContentType();
        if (!"image/jpeg".equals(contentType) && !"image/png".equals(contentType) && !"image/webp".equals(contentType)) {
            throw new IllegalArgumentException("Use a JPEG, PNG, or WebP image");
        }

        byte[] bytes = image.getBytes();
        boolean matchesType =
                "image/png".equals(contentType) && bytes.length > 8 && bytes[0] == (byte) 0x89 && bytes[1] == 0x50
                || "image/jpeg".equals(contentType) && bytes.length > 3 && bytes[0] == (byte) 0xff && bytes[1] == (byte) 0xd8
                || "image/webp".equals(contentType) && bytes.length > 12
                        && new String(bytes, 0, 4).equals("RIFF") && new String(bytes, 8, 4).equals("WEBP");
        if (!matchesType) throw new IllegalArgumentException("The uploaded file does not match its image type");

        String key = slideId + "/" + position + "/" + UUID.randomUUID();
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("Invalid image path");
        Files.createDirectories(target.getParent());
        Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
        return key;
    }

    public byte[] read(String key) throws IOException {
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) throw new IllegalArgumentException("Invalid image path");
        return Files.readAllBytes(path);
    }

    public void delete(String key) throws IOException {
        Path path = root.resolve(key).normalize();
        if (path.startsWith(root)) Files.deleteIfExists(path);
    }
}
