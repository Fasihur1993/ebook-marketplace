package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity @Table(name="refunds")
public class RefundRecord {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch=FetchType.LAZY) @JoinColumn(name="order_item_id",nullable=false,unique=true) private OrderItem orderItem;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="payment_id",nullable=false) private Payment payment;
    @Column(nullable=false,precision=10,scale=2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private RefundStatus status=RefundStatus.PENDING;
    @Column(name="provider_refund_id",length=200) private String providerRefundId;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="processed_at") private Instant processedAt;
    protected RefundRecord(){}
    public RefundRecord(OrderItem item,Payment payment,BigDecimal amount){this.orderItem=item;this.payment=payment;this.amount=amount;}
    public void processed(String providerId){status=RefundStatus.PROCESSED;providerRefundId=providerId;processedAt=Instant.now();}
    public void waiting(String providerId){providerRefundId=providerId;status=RefundStatus.PENDING;}
    public void failed(){status=RefundStatus.FAILED;}
    @PrePersist protected void onCreate(){createdAt=Instant.now();}
    public Long getId(){return id;} public OrderItem getOrderItem(){return orderItem;} public Payment getPayment(){return payment;} public BigDecimal getAmount(){return amount;} public RefundStatus getStatus(){return status;} public String getProviderRefundId(){return providerRefundId;} public Instant getCreatedAt(){return createdAt;} public Instant getProcessedAt(){return processedAt;}
}
