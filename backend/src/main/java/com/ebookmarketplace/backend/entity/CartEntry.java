package com.ebookmarketplace.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="cart_items",uniqueConstraints=@UniqueConstraint(name="uk_cart_user_product",columnNames={"user_id","product_type","product_id"}))
public class CartEntry {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id",nullable=false) private User user;
    @Enumerated(EnumType.STRING) @Column(name="product_type",nullable=false,length=20) private CartProductType productType;
    @Column(name="product_id",nullable=false) private Long productId;
    @Column(nullable=false) private int quantity;
    @Column(name="updated_at",nullable=false) private Instant updatedAt;
    protected CartEntry(){}
    public CartEntry(User user,CartProductType type,Long productId,int quantity){this.user=user;this.productType=type;this.productId=productId;this.quantity=quantity;}
    public void setQuantity(int quantity){this.quantity=quantity;this.updatedAt=Instant.now();}
    @PrePersist @PreUpdate protected void touch(){updatedAt=Instant.now();}
    public Long getId(){return id;} public User getUser(){return user;} public CartProductType getProductType(){return productType;} public Long getProductId(){return productId;} public int getQuantity(){return quantity;}
}
