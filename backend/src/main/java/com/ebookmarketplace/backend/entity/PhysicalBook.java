package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "physical_books")
public class PhysicalBook {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 200) private String title;
    @Column(nullable = false, unique = true, length = 220) private String slug;
    @Column(nullable = false, columnDefinition = "TEXT") private String description;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal price;
    @Column(nullable = false, length = 3) private String currency = "INR";
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "category_id", nullable = false) private Category category;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "created_by", nullable = false) private User createdBy;
    @Column(name = "cover_image_path", length = 500) private String coverImagePath;
    @Column(name = "cover_image_content_type", length = 100) private String coverImageContentType;
    @Column(nullable = false, unique = true, length = 80) private String sku;
    @Column(name = "isbn_print", length = 20) private String isbnPrint;
    @Enumerated(EnumType.STRING) @Column(name = "binding_type", nullable = false, length = 20) private BindingType bindingType;
    @Column(name = "stock_quantity", nullable = false) private int stockQuantity;
    @Column(name = "reserved_quantity", nullable = false) private int reservedQuantity;
    @Column(name = "weight_grams", nullable = false) private int weightGrams;
    @Column(name = "length_mm", nullable = false) private int lengthMm;
    @Column(name = "width_mm", nullable = false) private int widthMm;
    @Column(name = "height_mm", nullable = false) private int heightMm;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private PhysicalBookStatus status = PhysicalBookStatus.DRAFT;
    @Column(name = "published_at") private Instant publishedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected PhysicalBook() {}
    public PhysicalBook(String title, String slug, String description, BigDecimal price, Category category, User createdBy, String sku, String isbnPrint, BindingType bindingType, int stockQuantity, int weightGrams, int lengthMm, int widthMm, int heightMm) {
        this.title=title; this.slug=slug; this.description=description; this.price=price; this.category=category; this.createdBy=createdBy;
        this.sku=sku; this.isbnPrint=isbnPrint; this.bindingType=bindingType; this.stockQuantity=stockQuantity;
        this.weightGrams=weightGrams; this.lengthMm=lengthMm; this.widthMm=widthMm; this.heightMm=heightMm;
    }
    public void update(String title, String description, BigDecimal price, Category category, String sku, String isbnPrint, BindingType bindingType, int stockQuantity, int weightGrams, int lengthMm, int widthMm, int heightMm) {
        if (stockQuantity < reservedQuantity) throw new IllegalArgumentException("Stock cannot be lower than reserved quantity");
        this.title=title; this.description=description; this.price=price; this.category=category; this.sku=sku; this.isbnPrint=isbnPrint;
        this.bindingType=bindingType; this.stockQuantity=stockQuantity; this.weightGrams=weightGrams; this.lengthMm=lengthMm; this.widthMm=widthMm; this.heightMm=heightMm;
    }
    public void publish() { status=PhysicalBookStatus.PUBLISHED; publishedAt=Instant.now(); }
    public void unpublish() { status=PhysicalBookStatus.UNPUBLISHED; }
    public void reserve(int quantity) { if (quantity < 1 || stockQuantity-reservedQuantity < quantity) throw new IllegalStateException("OUT_OF_STOCK: " + title); reservedQuantity += quantity; }
    public void release(int quantity) { reservedQuantity=Math.max(0,reservedQuantity-quantity); }
    public void commitReservation(int quantity) { if (quantity > reservedQuantity || quantity > stockQuantity) throw new IllegalStateException("Reservation is no longer available"); reservedQuantity-=quantity; stockQuantity-=quantity; }
    public void restock(int quantity) { if (quantity < 1) throw new IllegalArgumentException("Quantity must be positive"); stockQuantity+=quantity; }
    @PrePersist protected void onCreate(){Instant now=Instant.now();createdAt=now;updatedAt=now;}
    @PreUpdate protected void onUpdate(){updatedAt=Instant.now();}
    public Long getId(){return id;} public String getTitle(){return title;} public String getSlug(){return slug;} public String getDescription(){return description;}
    public BigDecimal getPrice(){return price;} public String getCurrency(){return currency;} public Category getCategory(){return category;} public User getCreatedBy(){return createdBy;}
    public String getCoverImagePath(){return coverImagePath;} public String getSku(){return sku;} public String getIsbnPrint(){return isbnPrint;} public BindingType getBindingType(){return bindingType;}
    public String getCoverImageContentType(){return coverImageContentType;}
    public void setCoverImage(String path, String contentType){this.coverImagePath=path;this.coverImageContentType=contentType;}
    public int getStockQuantity(){return stockQuantity;} public int getReservedQuantity(){return reservedQuantity;} public int getAvailableQuantity(){return stockQuantity-reservedQuantity;}
    public int getWeightGrams(){return weightGrams;} public int getLengthMm(){return lengthMm;} public int getWidthMm(){return widthMm;} public int getHeightMm(){return heightMm;}
    public PhysicalBookStatus getStatus(){return status;} public Instant getPublishedAt(){return publishedAt;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
