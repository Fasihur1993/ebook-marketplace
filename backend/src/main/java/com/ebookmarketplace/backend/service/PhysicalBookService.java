package com.ebookmarketplace.backend.service;

import com.ebookmarketplace.backend.dto.PhysicalBookRequest;
import com.ebookmarketplace.backend.dto.PhysicalBookResponse;
import com.ebookmarketplace.backend.entity.*;
import com.ebookmarketplace.backend.exception.ResourceNotFoundException;
import com.ebookmarketplace.backend.repository.CategoryRepository;
import com.ebookmarketplace.backend.repository.PhysicalBookPreviewImageRepository;
import com.ebookmarketplace.backend.repository.PhysicalBookRepository;
import com.ebookmarketplace.backend.repository.UserRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.text.Normalizer;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PhysicalBookService {
    private static final Set<Integer> PREVIEW_POSITIONS = Set.of(1, 2, 3);
    private final PhysicalBookRepository books;
    private final PhysicalBookPreviewImageRepository previews;
    private final CategoryRepository categories;
    private final UserRepository users;
    private final PhysicalBookImageStorageService images;

    public PhysicalBookService(PhysicalBookRepository books, PhysicalBookPreviewImageRepository previews,
            CategoryRepository categories, UserRepository users, PhysicalBookImageStorageService images) {
        this.books = books;
        this.previews = previews;
        this.categories = categories;
        this.users = users;
        this.images = images;
    }

    @Transactional(readOnly = true)
    public Page<PhysicalBookResponse> publicList(int page, int size, String search) {
        PageRequest request = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 30),
                Sort.by(Sort.Direction.DESC, "publishedAt"));
        Page<PhysicalBook> result = search == null || search.isBlank()
                ? books.findAllByStatus(PhysicalBookStatus.PUBLISHED, request)
                : books.findAllByTitleContainingIgnoreCaseAndStatus(search.trim(), PhysicalBookStatus.PUBLISHED, request);
        return mapPage(result);
    }

    @Transactional(readOnly = true)
    public PhysicalBookResponse publicGet(String slug) {
        PhysicalBook book = books.findBySlugAndStatus(slug, PhysicalBookStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Physical book not found"));
        return responseMap(List.of(book)).get(book.getId());
    }

    @Transactional(readOnly = true)
    public Page<PhysicalBookResponse> adminList(int page, int size) {
        Page<PhysicalBook> result = books.findAll(PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "updatedAt")));
        return mapPage(result);
    }

    @Transactional(readOnly = true)
    public PhysicalBookResponse getResponse(Long id) {
        return responseMap(List.of(get(id))).get(id);
    }

    @Transactional(readOnly = true)
    public PhysicalBook get(Long id) {
        return books.findById(id).orElseThrow(() -> new ResourceNotFoundException("Physical book not found"));
    }

    @Transactional
    public PhysicalBookResponse create(PhysicalBookRequest request, String email) {
        User admin = users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("Administrator not found"));
        Category category = category(request.categoryId());
        String slug = slug(request.title());
        String base = slug;
        int suffix = 2;
        while (books.existsBySlug(slug)) slug = base + "-" + suffix++;
        if (books.existsBySku(request.sku().trim())) throw new IllegalArgumentException("SKU already exists");
        PhysicalBook book = books.save(new PhysicalBook(request.title().trim(), slug, request.description().trim(),
                request.price(), category, admin, request.sku().trim(), clean(request.isbnPrint()), request.bindingType(),
                request.stockQuantity(), request.weightGrams(), request.lengthMm(), request.widthMm(), request.heightMm()));
        return PhysicalBookResponse.from(book, List.of());
    }

    @Transactional
    public PhysicalBookResponse update(Long id, PhysicalBookRequest request) {
        PhysicalBook book = get(id);
        Category category = category(request.categoryId());
        if (!book.getSku().equalsIgnoreCase(request.sku().trim()) && books.existsBySku(request.sku().trim())) {
            throw new IllegalArgumentException("SKU already exists");
        }
        book.update(request.title().trim(), request.description().trim(), request.price(), category, request.sku().trim(),
                clean(request.isbnPrint()), request.bindingType(), request.stockQuantity(), request.weightGrams(),
                request.lengthMm(), request.widthMm(), request.heightMm());
        return responseMap(List.of(book)).get(id);
    }

    @Transactional
    public PhysicalBookResponse publish(Long id) {
        PhysicalBook book = get(id);
        book.publish();
        return responseMap(List.of(book)).get(id);
    }

    @Transactional
    public PhysicalBookResponse unpublish(Long id) {
        PhysicalBook book = get(id);
        book.unpublish();
        return responseMap(List.of(book)).get(id);
    }

    @Transactional
    public PhysicalBookResponse uploadCover(Long id, MultipartFile file) throws IOException {
        PhysicalBook book = get(id);
        PhysicalBookImageStorageService.StoredImage stored = images.store(id, "cover", file);
        String previousPath = book.getCoverImagePath();
        book.setCoverImage(stored.key(), stored.contentType());
        if (previousPath != null) images.delete(previousPath);
        return responseMap(List.of(book)).get(id);
    }

    @Transactional
    public PhysicalBookResponse uploadPreview(Long id, int position, MultipartFile file) throws IOException {
        requirePreviewPosition(position);
        PhysicalBook book = get(id);
        PhysicalBookImageStorageService.StoredImage stored = images.store(id, "previews/" + position, file);
        PhysicalBookPreviewImage preview = previews.findByPhysicalBookIdAndPosition(id, position).orElse(null);
        String previousPath = preview == null ? null : preview.getImageStoragePath();
        if (preview == null) previews.save(new PhysicalBookPreviewImage(book, position, stored.key(), stored.contentType()));
        else preview.replaceImage(stored.key(), stored.contentType());
        if (previousPath != null) images.delete(previousPath);
        return responseMap(List.of(book)).get(id);
    }

    @Transactional
    public PhysicalBookResponse deletePreview(Long id, int position) throws IOException {
        requirePreviewPosition(position);
        PhysicalBook book = get(id);
        previews.findByPhysicalBookIdAndPosition(id, position).ifPresent(preview -> {
            try {
                images.delete(preview.getImageStoragePath());
            } catch (IOException exception) {
                throw new IllegalStateException("Preview image could not be deleted", exception);
            }
            previews.delete(preview);
        });
        return responseMap(List.of(book)).get(id);
    }

    @Transactional(readOnly = true)
    public ImageFile adminCover(Long id) {
        return coverImage(get(id));
    }

    @Transactional(readOnly = true)
    public ImageFile publicCover(Long id) {
        PhysicalBook book = publishedBook(id);
        return coverImage(book);
    }

    @Transactional(readOnly = true)
    public ImageFile adminPreview(Long id, int position) {
        return previewImage(get(id), position);
    }

    @Transactional(readOnly = true)
    public ImageFile publicPreview(Long id, int position) {
        return previewImage(publishedBook(id), position);
    }

    public byte[] readImage(String key) throws IOException { return images.read(key); }

    private ImageFile coverImage(PhysicalBook book) {
        if (book.getCoverImagePath() == null) throw new ResourceNotFoundException("Cover image not found");
        return new ImageFile(book.getCoverImagePath(), book.getCoverImageContentType());
    }

    private ImageFile previewImage(PhysicalBook book, int position) {
        requirePreviewPosition(position);
        PhysicalBookPreviewImage preview = previews.findByPhysicalBookIdAndPosition(book.getId(), position)
                .orElseThrow(() -> new ResourceNotFoundException("Preview image not found"));
        return new ImageFile(preview.getImageStoragePath(), preview.getImageContentType());
    }

    private PhysicalBook publishedBook(Long id) {
        return books.findById(id).filter(book -> book.getStatus() == PhysicalBookStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Physical book not found"));
    }

    private Page<PhysicalBookResponse> mapPage(Page<PhysicalBook> page) {
        Map<Long, PhysicalBookResponse> mapped = responseMap(page.getContent());
        return page.map(book -> mapped.get(book.getId()));
    }

    private Map<Long, PhysicalBookResponse> responseMap(List<PhysicalBook> bookList) {
        if (bookList.isEmpty()) return Map.of();
        List<Long> ids = bookList.stream().map(PhysicalBook::getId).toList();
        Map<Long, List<PhysicalBookPreviewImage>> grouped = previews
                .findAllByPhysicalBookIdInOrderByPhysicalBookIdAscPositionAsc(ids).stream()
                .collect(Collectors.groupingBy(preview -> preview.getPhysicalBook().getId()));
        return bookList.stream().collect(Collectors.toMap(PhysicalBook::getId,
                book -> PhysicalBookResponse.from(book, grouped.getOrDefault(book.getId(), List.of()))));
    }

    private Category category(Long id) {
        Category category = categories.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (!category.isActive()) throw new IllegalArgumentException("Cannot use an inactive category");
        return category;
    }

    private static void requirePreviewPosition(int position) {
        if (!PREVIEW_POSITIONS.contains(position)) throw new IllegalArgumentException("Preview position must be between 1 and 3");
    }

    private static String slug(String title) {
        String normalized = Normalizer.normalize(title, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String value = normalized.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return value.substring(0, Math.min(value.length(), 200));
    }

    private static String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    public record ImageFile(String key, String contentType) {}
}
