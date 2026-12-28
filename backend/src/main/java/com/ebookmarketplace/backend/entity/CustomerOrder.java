
package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "orders")
public class CustomerOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "shipping_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal shippingFee = BigDecimal.ZERO;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "shipping_address_snapshot", columnDefinition = "jsonb")
    private Map<String, String> shippingAddressSnapshot;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    protected CustomerOrder() {
    }

    public CustomerOrder(User user, BigDecimal totalAmount, String currency) {
        this.user = user;
        this.totalAmount = totalAmount;
        this.subtotal = totalAmount;
        this.currency = currency;
    }

    public CustomerOrder(User user, BigDecimal subtotal, BigDecimal shippingFee, Map<String, String> addressSnapshot, String currency) {
        this.user = user;
        this.subtotal = subtotal;
        this.shippingFee = shippingFee;
        this.totalAmount = subtotal.add(shippingFee);
        this.shippingAddressSnapshot = addressSnapshot;
        this.currency = currency;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }

    public void markPaymentSubmitted() {
        this.status = OrderStatus.PAYMENT_SUBMITTED;
    }

    public void markPaid() {
        boolean digital = items.stream().anyMatch(item -> item.getProductType() == CartProductType.DIGITAL);
        boolean physical = items.stream().anyMatch(item -> item.getProductType() == CartProductType.PHYSICAL);
        this.status = digital && physical ? OrderStatus.PARTIALLY_FULFILLED : OrderStatus.PAID;
        this.paidAt = Instant.now();
    }

    public void markFulfilledIfComplete() {
        boolean done = items.stream().filter(item -> item.getProductType() == CartProductType.PHYSICAL)
                .allMatch(item -> item.getFulfillmentStatus() == FulfillmentStatus.DELIVERED
                        || item.getFulfillmentStatus() == FulfillmentStatus.CANCELLED
                        || item.getFulfillmentStatus() == FulfillmentStatus.RETURNED
                        || item.getFulfillmentStatus() == FulfillmentStatus.RTO);
        if (done && items.stream().anyMatch(item -> item.getProductType() == CartProductType.PHYSICAL)) status = OrderStatus.FULFILLED;
    }

    public void markPaymentRejected() {
        if (this.status != OrderStatus.PAYMENT_SUBMITTED) {
            throw new IllegalStateException(
                    "Only orders with submitted payments can be returned to pending payment");
        }

        this.status = OrderStatus.PENDING_PAYMENT;
    }

    public void cancel() {
        this.status = OrderStatus.CANCELLED;
    }

    public void expire() { this.status = OrderStatus.EXPIRED; }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getShippingFee() { return shippingFee; }
    public Map<String, String> getShippingAddressSnapshot() { return shippingAddressSnapshot; }

    public String getCurrency() {
        return currency;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public Instant getUpdatedAt() { return updatedAt; }
}
