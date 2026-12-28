package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="inventory_reservations")
public class InventoryReservation {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch=FetchType.LAZY) @JoinColumn(name="order_item_id",nullable=false,unique=true) private OrderItem orderItem;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="physical_book_id",nullable=false) private PhysicalBook physicalBook;
    @Column(nullable=false) private int quantity;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private ReservationStatus status=ReservationStatus.ACTIVE;
    @Column(name="expires_at",nullable=false) private Instant expiresAt;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at",nullable=false) private Instant updatedAt;
    protected InventoryReservation(){}
    public InventoryReservation(OrderItem item,PhysicalBook book,int quantity,Instant expiresAt){this.orderItem=item;this.physicalBook=book;this.quantity=quantity;this.expiresAt=expiresAt;}
    public void commit(){if(status!=ReservationStatus.ACTIVE)throw new IllegalStateException("Reservation is not active");physicalBook.commitReservation(quantity);status=ReservationStatus.COMMITTED;}
    public void release(ReservationStatus next){if(status!=ReservationStatus.ACTIVE)return;physicalBook.release(quantity);status=next;}
    public void reactivate(Instant newExpiry){if(status==ReservationStatus.ACTIVE)throw new IllegalStateException("Reservation is already active");physicalBook.reserve(quantity);status=ReservationStatus.ACTIVE;expiresAt=newExpiry;}
    @PrePersist protected void onCreate(){Instant now=Instant.now();createdAt=now;updatedAt=now;}
    @PreUpdate protected void onUpdate(){updatedAt=Instant.now();}
    public Long getId(){return id;} public OrderItem getOrderItem(){return orderItem;} public PhysicalBook getPhysicalBook(){return physicalBook;} public int getQuantity(){return quantity;} public ReservationStatus getStatus(){return status;} public Instant getExpiresAt(){return expiresAt;}
}
