
package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "order_items", uniqueConstraints = @UniqueConstraint(name = "uk_order_items_order_ebook", columnNames = {
        "order_id", "ebook_id" }))
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ebook_id")
    private Ebook ebook;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "physical_book_id")
    private PhysicalBook physicalBook;

    @Enumerated(EnumType.STRING)
    @Column(name = "product_type", nullable = false, length = 20)
    private CartProductType productType = CartProductType.DIGITAL;

    @Column(name = "ebook_title", nullable = false, length = 200)
    private String ebookTitle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(nullable = false)
    private Integer quantity = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "fulfillment_status", length = 30)
    private FulfillmentStatus fulfillmentStatus;

    @Column(name = "courier_name", length = 120)
    private String courierName;

    @Column(name = "tracking_number", length = 120)
    private String trackingNumber;

    @Column(name = "tracking_url", length = 500)
    private String trackingUrl;

    @Column(name = "shipped_at")
    private Instant shippedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected OrderItem() {
    }

    public OrderItem(
            Ebook ebook,
            BigDecimal unitPrice,
            String currency) {
        this.ebook = ebook;
        this.ebookTitle = ebook.getTitle();
        this.author = ebook.getAuthor();
        this.unitPrice = unitPrice;
        this.currency = currency;
        this.quantity = 1;
    }

    public OrderItem(PhysicalBook book, BigDecimal unitPrice, String currency, int quantity) {
        this.physicalBook = book;
        this.productType = CartProductType.PHYSICAL;
        this.ebookTitle = book.getTitle();
        this.unitPrice = unitPrice;
        this.currency = currency;
        this.quantity = quantity;
        this.fulfillmentStatus = FulfillmentStatus.AWAITING_SHIPMENT;
    }

    public void updateFulfillment(FulfillmentStatus status, String courier, String tracking, String url) {
        this.fulfillmentStatus = status;
        this.courierName = courier;
        this.trackingNumber = tracking;
        this.trackingUrl = url;
        if (status == FulfillmentStatus.SHIPPED) this.shippedAt = Instant.now();
        if (status == FulfillmentStatus.DELIVERED) this.deliveredAt = Instant.now();
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    void setOrder(CustomerOrder order) {
        this.order = order;
    }

    public Long getId() {
        return id;
    }

    public CustomerOrder getOrder() {
        return order;
    }

    public Ebook getEbook() {
        return ebook;
    }

    public PhysicalBook getPhysicalBook() { return physicalBook; }
    public CartProductType getProductType() { return productType; }

    public String getEbookTitle() {
        return ebookTitle;
    }

    public User getAuthor() {
        return author;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public String getCurrency() {
        return currency;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public FulfillmentStatus getFulfillmentStatus() { return fulfillmentStatus; }
    public String getCourierName() { return courierName; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getTrackingUrl() { return trackingUrl; }
    public Instant getShippedAt() { return shippedAt; }
    public Instant getDeliveredAt() { return deliveredAt; }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
