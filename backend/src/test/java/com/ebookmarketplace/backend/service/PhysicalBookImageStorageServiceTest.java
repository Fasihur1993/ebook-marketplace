package com.ebookmarketplace.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class PhysicalBookImageStorageServiceTest {
    @TempDir Path tempDir;

    @Test
    void storesReadsAndDeletesValidatedImage() throws Exception {
        PhysicalBookImageStorageService storage = new PhysicalBookImageStorageService(tempDir.toString(), 1024);
        byte[] jpeg = {(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0x01, 0x02};
        MockMultipartFile file = new MockMultipartFile("image", "cover.jpg", "image/jpeg", jpeg);

        PhysicalBookImageStorageService.StoredImage saved = storage.store(12L, "cover", file);

        assertEquals("image/jpeg", saved.contentType());
        assertArrayEquals(jpeg, storage.read(saved.key()));
        storage.delete(saved.key());
        assertFalse(Files.exists(tempDir.resolve(saved.key())));
    }

    @Test
    void rejectsMismatchedImageContentAndOversizedImage() throws Exception {
        PhysicalBookImageStorageService storage = new PhysicalBookImageStorageService(tempDir.toString(), 4);
        MockMultipartFile spoofed = new MockMultipartFile("image", "cover.jpg", "image/jpeg", new byte[] {1, 2, 3, 4});
        MockMultipartFile oversized = new MockMultipartFile("image", "cover.jpg", "image/jpeg", new byte[] {1, 2, 3, 4, 5});

        assertThrows(IllegalArgumentException.class, () -> storage.store(12L, "cover", spoofed));
        assertThrows(IllegalArgumentException.class, () -> storage.store(12L, "cover", oversized));
    }

    @Test
    void rejectsStorageTraversalKeys() throws Exception {
        PhysicalBookImageStorageService storage = new PhysicalBookImageStorageService(tempDir.toString(), 1024);
        assertThrows(IllegalArgumentException.class, () -> storage.read("../outside.jpg"));
    }
}
