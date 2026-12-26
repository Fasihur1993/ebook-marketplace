package com.ebookmarketplace.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

@Service
public class BlogImageStorageService {
    private final Path root;
    private final long maxBytes;
    public BlogImageStorageService(
            @Value("${blog.storage.image-location:./private-storage/blog/images}") String location,
            @Value("${blog.storage.max-image-size-bytes:5242880}") long maxBytes) throws IOException {
        root = Paths.get(location).toAbsolutePath().normalize();
        Files.createDirectories(root);
        this.maxBytes = maxBytes;
    }
    public String store(Long postId, MultipartFile image) throws IOException {
        if (image.isEmpty() || image.getSize() > maxBytes) throw new IllegalArgumentException("Image must be non-empty and at most 5 MB");
        String type = image.getContentType();
        if (!"image/jpeg".equals(type) && !"image/png".equals(type) && !"image/webp".equals(type)) throw new IllegalArgumentException("Use a JPEG, PNG, or WebP image");
        byte[] bytes = image.getBytes();
        boolean valid = type.equals("image/png") && bytes.length > 8 && bytes[0] == (byte) 0x89 && bytes[1] == 0x50
                || type.equals("image/jpeg") && bytes.length > 3 && bytes[0] == (byte) 0xff && bytes[1] == (byte) 0xd8
                || type.equals("image/webp") && bytes.length > 12 && new String(bytes, 0, 4).equals("RIFF") && new String(bytes, 8, 4).equals("WEBP");
        if (!valid) throw new IllegalArgumentException("The uploaded file does not match its image type");
        String key = postId + "/" + UUID.randomUUID();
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
