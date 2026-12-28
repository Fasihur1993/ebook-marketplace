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
public class PhysicalBookImageStorageService {
    private static final long DEFAULT_MAX_BYTES = 5L * 1024 * 1024;
    private final Path root;
    private final long maxBytes;

    public PhysicalBookImageStorageService(
            @Value("${physical-book.storage.location:./private-storage/physical-books}") String location,
            @Value("${physical-book.storage.max-image-size-bytes:5242880}") long maxBytes) throws IOException {
        root = Paths.get(location).toAbsolutePath().normalize();
        this.maxBytes = maxBytes > 0 ? maxBytes : DEFAULT_MAX_BYTES;
        Files.createDirectories(root);
    }

    public StoredImage store(Long bookId, String kind, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty() || file.getSize() > maxBytes) {
            throw new IllegalArgumentException("Image must be non-empty and at most 5 MB");
        }
        String contentType = file.getContentType();
        if (!"image/jpeg".equals(contentType) && !"image/png".equals(contentType) && !"image/webp".equals(contentType)) {
            throw new IllegalArgumentException("Use a JPEG, PNG, or WebP image");
        }
        byte[] bytes = file.getBytes();
        boolean valid = "image/png".equals(contentType) && bytes.length >= 8
                && (bytes[0] & 0xff) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4e && bytes[3] == 0x47
                || "image/jpeg".equals(contentType) && bytes.length >= 3
                && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8 && (bytes[2] & 0xff) == 0xff
                || "image/webp".equals(contentType) && bytes.length >= 12
                && "RIFF".equals(new String(bytes, 0, 4)) && "WEBP".equals(new String(bytes, 8, 4));
        if (!valid) throw new IllegalArgumentException("The uploaded file does not match its image type");

        String key = bookId + "/" + kind + "/" + UUID.randomUUID();
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("Invalid image storage key");
        Files.createDirectories(target.getParent());
        Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
        return new StoredImage(key, contentType);
    }

    public byte[] read(String key) throws IOException {
        Path target = resolve(key);
        return Files.readAllBytes(target);
    }

    public void delete(String key) throws IOException {
        if (key != null) Files.deleteIfExists(resolve(key));
    }

    private Path resolve(String key) {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root) || target.equals(root)) throw new IllegalArgumentException("Invalid image storage key");
        return target;
    }

    public record StoredImage(String key, String contentType) {}
}
